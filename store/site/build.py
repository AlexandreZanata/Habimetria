"""Builds the public pages. `build.py` writes a draft to look at; with
`--publish` it writes the folder to upload and refuses missing fields."""
import html
import json
from pathlib import Path
import re
import shutil
from string import Template
import sys

from render import document

HERE = Path(__file__).resolve().parent
TEXTS = HERE.parent / "pt-BR"
ROOT = HERE.parent.parent
FONTS = ROOT / "app/composeApp/src/commonMain/composeResources/font"
BRAND = ROOT / "docs/05-mobile/assets"
ADDRESS = "https://habimetria.comerc.app.br"
# One page made of three files, in this order.
POLICY = ("privacy_policy.md", "privacy_google.md", "privacy_rights.md")

# Key in owner.json and what the texts call it in `[PREENCHER: ...]`.
FIELDS = {
    "publisher": "nome ou razão social e CPF ou CNPJ",
    "email": "e-mail de contato",
    "privacy_email": "e-mail de privacidade",
    "effective_date": "data",
    "jurisdiction": "foro, após revisão jurídica",
    "legal_bases": "bases legais da conta, após revisão jurídica",
}
ADDRESSES = ("email", "privacy_email")
PENDING = re.compile(r"\[PREENCHER: ([^\]]+)\]")
EMAIL = re.compile(r"[^\s@<>\":]+@[^\s@<>\"]+\.[a-z]+")
PLAY = re.compile(r"https://play\.google\.com/store/apps/details\?id=[A-Za-z0-9._]+")


def owner_values(file):
    values = json.loads(file.read_text(encoding="utf-8")) if file.exists() else {}
    if not isinstance(values, dict):
        raise ValueError("owner.json must hold fields between { }")
    unknown = set(values) - set(FIELDS) - {"play_url"}
    if unknown:
        raise ValueError("owner.json has unknown fields: " + ", ".join(sorted(unknown)))
    for key, value in values.items():
        if not isinstance(value, str) or len(value.strip().splitlines()) > 1:
            raise ValueError(f"owner.json: {key} must be one line between quotes")
    values = {key: value.strip() for key, value in values.items()}
    for key in ADDRESSES:
        if values.get(key) and not EMAIL.fullmatch(values[key]):
            raise ValueError(f"owner.json: {key} is not an address")
    if values.get("play_url") and not PLAY.fullmatch(values["play_url"]):
        raise ValueError("owner.json: play_url is not a page of Google Play")
    return values


def fill(page, values):
    shown = {FIELDS[key]: html.escape(value) for key, value in values.items() if key in FIELDS and value}
    for field in (FIELDS[key] for key in ADDRESSES):
        if field in shown:
            # Cloudflare hides addresses behind a script; the marks keep it readable.
            shown[field] = f'<!--email_off--><a href="mailto:{shown[field]}">{shown[field]}</a><!--/email_off-->'
    return PENDING.sub(lambda match: shown.get(match[1], match[0]), page)


def home(values):
    link = values.get("play_url")
    play = f'<a class="button" href="{html.escape(link)}">Baixar na Google Play</a>' if link else ""
    return Template((HERE / "home.html").read_text(encoding="utf-8")).substitute(play=play)


def text(*names):
    return "\n".join((TEXTS / name).read_text(encoding="utf-8") for name in names)


def pages(values):
    policy, terms, deletion = (document(text(*names)) for names in (POLICY, ["terms.md"], ["account_deletion.md"]))
    missing = (HERE / "not_found.html").read_text(encoding="utf-8")
    return {
        "index.html": ("Habimetria: Vistoria de Imóvel", "/", "home", home(values)),
        "privacidade/index.html": ("Política de privacidade do Habimetria", "/privacidade/", "text", policy),
        "termos/index.html": ("Termos de uso do Habimetria", "/termos/", "text", terms),
        "excluir-conta/index.html": ("Excluir a conta do Habimetria", "/excluir-conta/", "text", deletion),
        "404.html": ("Página não encontrada", None, "text", missing),
    }


def build(target, values, publish):
    layout = Template((HERE / "layout.html").read_text(encoding="utf-8"))
    result, pending = {}, set()
    for file, (title, path, kind, body) in pages(values).items():
        head = f'<link rel="canonical" href="{ADDRESS}{path}">' if path and publish else \
            '<meta name="robots" content="noindex">'
        draft = "" if publish else '<p class="draft">Rascunho, não publicar.</p>'
        page = fill(layout.substitute(title=title, head=head, draft=draft, kind=kind, body=body), values)
        pending.update(PENDING.findall(page))
        result[file] = page
    if publish and pending:
        raise ValueError("fill in store/site/owner.json: " + "; ".join(sorted(pending)))
    write(target, result)
    return sorted(pending)


def write(folder, result):
    """The final name appears only when every file is in place."""
    target = folder.with_name(folder.name + ".part")
    shutil.rmtree(target, ignore_errors=True)
    for file, page in result.items():
        (target / file).parent.mkdir(parents=True, exist_ok=True)
        (target / file).write_text(page, encoding="utf-8")
    for source in (HERE / "style.css", BRAND / "habimetria-icon.svg"):
        shutil.copy(source, target)
    shutil.copytree(HERE / "images", target / "images")
    (target / "fonts").mkdir()
    for name in ("manrope_regular.ttf", "manrope_semibold.ttf", "OFL.txt"):
        shutil.copy(FONTS / name, target / "fonts")
    shutil.rmtree(folder, ignore_errors=True)
    target.rename(folder)


if __name__ == "__main__":
    final = sys.argv[1:] == ["--publish"]
    folder = HERE / "build" / ("publicar" if final else "rascunho")
    shutil.rmtree(folder, ignore_errors=True)  # An old one could be uploaded by mistake.
    try:
        left = build(folder, owner_values(HERE / "owner.json"), final)
    except ValueError as problem:
        sys.exit(str(problem))
    print(f"{folder.relative_to(ROOT)}: ready")
    for field in left:
        print("to fill: " + field)
