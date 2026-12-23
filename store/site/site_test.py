"""Checks of the public pages: what is written, linked and left unfilled."""
from pathlib import Path
import re
import sys
import tempfile
import unittest
from unittest import mock

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE.parent))
sys.path.insert(0, str(HERE))

import build
from render import document
from verify_listing import FORBIDDEN

OWNER = {"publisher": "Pessoa <Fictícia> & Cia", "email": "contato@example.test",
         "privacy_email": "privacidade@example.test",
         "effective_date": "1/1/2027", "jurisdiction": "foro fictício"}


def scratch(test):
    folder = tempfile.TemporaryDirectory()
    test.addCleanup(folder.cleanup)
    return Path(folder.name)


def written(test, values, publish):
    folder = scratch(test) / "pages"
    pending = build.build(folder, values, publish)
    return folder, {str(file.relative_to(folder)): file.read_text(encoding="utf-8")
                    for file in sorted(folder.rglob("*.html"))}, pending


class PagesTest(unittest.TestCase):
    def test_nothing_is_published_with_missing_fields(self):
        for missing in OWNER:
            with self.assertRaisesRegex(ValueError, re.escape(build.FIELDS[missing])):
                written(self, {**OWNER, missing: ""}, True)

    def test_a_draft_says_it_is_one_and_stays_out_of_search(self):
        _, pages, pending = written(self, {}, False)
        self.assertEqual(sorted(build.FIELDS.values()), pending)
        for page in pages.values():
            self.assertIn("Rascunho, não publicar.", page)
            self.assertIn('content="noindex"', page)

    def test_published_pages_are_filled_and_escaped(self):
        _, pages, _ = written(self, OWNER, True)
        self.assertEqual({"index.html", "privacidade/index.html", "termos/index.html", "404.html"}, set(pages))
        for name, page in pages.items():
            self.assertNotIn("[PREENCHER", page)
            self.assertNotIn('class="draft"', page)
            self.assertIn("Pessoa &lt;Fictícia&gt; &amp; Cia", page)
            self.assertIn('<!--email_off--><a href="mailto:contato@example.test">', page)
            self.assertEqual(name == "404.html", "noindex" in page)
        # Only the policy sends people to the privacy address.
        for name, page in pages.items():
            self.assertEqual(name == "privacidade/index.html", 'href="mailto:privacidade@example.test"' in page)

    def test_every_link_and_file_exists(self):
        folder, pages, _ = written(self, OWNER, True)
        for page in pages.values():
            for link in re.findall(r'(?:href|src)="(/[^"]*)"', page):
                path, _, anchor = link.partition("#")
                file = folder / path.lstrip("/")
                file = file / "index.html" if path.endswith("/") else file
                self.assertTrue(file.is_file(), link)
                if anchor:
                    self.assertIn(f'id="{anchor}"', file.read_text(encoding="utf-8"))
        for link in re.findall(r"url\((/[^)]+)\)", (folder / "style.css").read_text(encoding="utf-8")):
            self.assertTrue((folder / link.lstrip("/")).is_file(), link)

    def test_the_home_page_claims_nothing_the_listing_may_not(self):
        text = (HERE / "home.html").read_text(encoding="utf-8")
        self.assertEqual([], [claim.group(0) for claim in FORBIDDEN.finditer(text)])

    def test_nothing_comes_from_another_site(self):
        folder, pages, _ = written(self, OWNER, True)
        for page in pages.values():
            self.assertNotIn("<script", page)
            self.assertEqual([], re.findall(r'src="(?!/)[^"]*"|<link (?!rel="canonical")[^>]*href="(?!/)[^"]*"', page))
        style = (folder / "style.css").read_text(encoding="utf-8")
        self.assertEqual([], re.findall(r"@import|url\((?!/)[^)]*\)", style))

    def test_headers_addresses_and_download_button(self):
        link = "https://play.google.com/store/apps/details?id=br.app.comerc.habimetria"
        _, pages, _ = written(self, {**OWNER, "play_url": link}, True)
        rules = (HERE / "habimetria.caddy").read_text(encoding="utf-8")
        self.assertIn(build.ADDRESS.removeprefix("https://") + " {", rules)
        for rule in ("default-src 'none'", "style-src 'self'", "font-src 'self'", "img-src 'self'", "no-transform"):
            self.assertIn(rule, rules)
        self.assertIn(f'<a class="button" href="{link}">', pages["index.html"])
        for file, path in (("index.html", "/"), ("privacidade/index.html", "/privacidade/"), ("termos/index.html", "/termos/")):
            self.assertIn(f'<link rel="canonical" href="https://habimetria.comerc.app.br{path}">', pages[file])
        for page in pages.values():
            self.assertIn('href="#conteudo"', page)
            self.assertIn('<main id="conteudo">', page)

    def test_the_picture_is_a_real_capture_with_its_own_size(self):
        picture = (HERE / "images/concluida.webp").read_bytes()
        self.assertGreater(len(picture), 10_000, "a flat picture has almost no bytes")
        width, height = (int.from_bytes(picture[at:at + 2], "little") & 0x3FFF for at in (26, 28))
        self.assertIn(f'width="{width}" height="{height}"', (HERE / "home.html").read_text(encoding="utf-8"))

    def test_a_failed_copy_leaves_no_folder_to_upload(self):
        folder = scratch(self) / "pages"
        with mock.patch.object(build, "BRAND", Path("/nowhere")), self.assertRaises(OSError):
            build.build(folder, OWNER, True)
        self.assertFalse(folder.exists())

    def test_the_whole_text_reaches_the_page(self):
        for source in ("privacy_policy.md", "terms.md"):
            markdown = (build.TEXTS / source).read_text(encoding="utf-8")
            page = re.sub(r"<[^>]+>", " ", document(markdown))
            for word in ("&lt;", "&gt;", "&amp;"):
                page = page.replace(word, " ")
            words = lambda text: re.findall(r"[^\W_]{2,}", text)
            self.assertEqual(words(markdown), words(page))

    def test_unknown_markdown_stops_the_build(self):
        for text in ("### Título", "| a | b |", "1. um", "1) um", "[a](b)", "[a][1]", "texto\n- item", "- item\ntexto",
                     "# Título\ntexto", "- item\n  - outro", "* item", "---", "Título\n=====", "um *itálico*", "um _itálico_",
                     "**aberto", "`aberto", "<http://a.test>"):
            with self.assertRaises(ValueError, msg=text):
                document(text)

    def test_owner_file_is_checked(self):
        file = scratch(self) / "owner.json"
        for content in ('{"e-mail": "a@example.test"}', '{"email": "a"}', '{"email": "mailto:a@example.test"}', '{"privacy_email": "a"}', "[]", "{",
                        '{"play_url": "https://example.test"}', '{"publisher": null}', '{"publisher": "a\\nb"}'):
            file.write_text(content, encoding="utf-8")
            with self.assertRaises(ValueError):
                build.owner_values(file)


if __name__ == "__main__":
    unittest.main()
