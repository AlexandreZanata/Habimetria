"""Checks the Play listing texts: character limits and claims we never make."""
from pathlib import Path
import re
import sys

LISTING = Path(__file__).resolve().parent / "pt-BR"
LIMITS = {
    "title.txt": 30,
    "short_description.txt": 80,
    "full_description.txt": 4000,
    "release_notes/*.txt": 500,
}
# The texts may say what the app does not replace, so `laudo técnico` and
# `orientação jurídica` are allowed; a claim of legal weight is not. Saving to
# Google Drive is never presented as a backup: Google does not allow that use.
FORBIDDEN = re.compile(
    r"validade (jurídica|legal)|valor (jurídico|legal)|\bprovas?\b|\bcertificad[oa]s?\b"
    r"|laudo oficial|\bABNT\b|à prova de|100% segur[oa]|\bgarantid[oa]s?\b"
    r"|\bback-?ups?\b|cópias? de segurança",
    re.IGNORECASE,
)


# Play requires a visible disclaimer and the original sources in the listing.
# These links cover the technical report form and the external signing guide.
OFFICIAL_SOURCES = (
    "https://www.confea.org.br/servicos-prestados/anotacao-de-responsabilidade-tecnica-art",
    "https://caubr.gov.br/rrt-a-importancia-do-registro-para-arquitetos-e-urbanistas-no-mercado/",
    "https://www.gov.br/governodigital/pt-br/identidade/assinatura-eletronica/assinatura-eletronica/",
    "https://validar.iti.gov.br/",
    "https://www.gov.br/iti/pt-br/assuntos/icp-brasil/autoridades-de-carimbo-do-tempo",
    "https://www.gov.br/iti/pt-br/assuntos/icp-brasil",
)


def check_disclosure(text):
    opening = text.partition("\n")[0].casefold()
    if "não representa nenhuma entidade governamental ou política" not in opening:
        yield "full_description.txt: put the independence notice in the first paragraph"
    lines = set(text.splitlines())
    for source in OFFICIAL_SOURCES:
        if source not in lines:
            yield f"full_description.txt: missing official source {source}"


def problems():
    for pattern, limit in LIMITS.items():
        files = sorted(LISTING.glob(pattern))
        if not files:
            yield f"{pattern}: missing"
        for file in files:
            text = file.read_text(encoding="utf-8").strip()
            name = file.relative_to(LISTING)
            if not 0 < len(text) <= limit:
                yield f"{name}: {len(text)} characters, limit {limit}"
            if name == Path("full_description.txt"):
                yield from check_disclosure(text)
            for claim in FORBIDDEN.finditer(text):
                yield f"{name}: claim not allowed: {claim.group(0)}"
            print(f"{name}: {len(text)}/{limit}")


def pending():
    for file in sorted(LISTING.glob("*.md")):
        count = file.read_text(encoding="utf-8").count("[PREENCHER")
        if count:
            print(f"{file.name}: {count} field(s) for the owner to fill")


if __name__ == "__main__":
    found = list(problems())
    pending()
    for problem in found:
        print(problem, file=sys.stderr)
    sys.exit(1 if found else 0)
