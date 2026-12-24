"""Turns the public texts into HTML. It knows only the Markdown those
texts use and stops on anything else, so nothing is published half converted."""
import html
import re
import unicodedata

UNKNOWN_LINE = re.compile(r"^(#{3,}|>|\d+[.)] |[*+] |\s+([-*+]|\d+[.)]) |[-*_=]{3,}\s*$)")
UNKNOWN_TEXT = re.compile(r"[*`|<]|\]\(|\]\[|\b_[^_]+_\b")
INLINE = re.compile(r"\*\*(?P<bold>.+?)\*\*|`(?P<label>[^`]+)`|<(?P<link>https://[^>\s]+)>")


def slug(title):
    plain = unicodedata.normalize("NFKD", title).encode("ascii", "ignore").decode()
    return re.sub(r"[^a-z0-9]+", "-", plain.lower()).strip("-")


def plain(text):
    if UNKNOWN_TEXT.search(text):
        raise ValueError("Markdown not supported here: " + text)
    return html.escape(text, quote=False)


def inline(text):
    parts, end = [], 0
    for match in INLINE.finditer(text):
        parts.append(plain(text[end:match.start()]))
        if match["bold"]:
            parts.append(f"<strong>{inline(match['bold'])}</strong>")
        elif match["label"]:
            parts.append(f"<b>{html.escape(match['label'], quote=False)}</b>")
        else:
            address = html.escape(match["link"])
            parts.append(f'<a href="{address}">{address}</a>')
        end = match.end()
    parts.append(plain(text[end:]))
    return "".join(parts)


def heading(line):
    level, title = (1, line[2:]) if line.startswith("# ") else (2, line[3:])
    return f'<h{level} id="{slug(title)}">{inline(title)}</h{level}>'


def listing(lines):
    items = []
    for line in lines:
        if line.startswith("- "):
            items.append(line[2:])
        elif line.startswith("  "):
            items[-1] += " " + line.strip()
        else:
            raise ValueError("text glued to a list: " + line)
    return "<ul>" + "".join(f"<li>{inline(item)}</li>" for item in items) + "</ul>"


def facts(lines):
    """The lines under the title, each one `name: value`."""
    pairs = (line.split(": ", 1) for line in lines)
    return "<dl>" + "".join(f"<div><dt>{inline(k)}</dt><dd>{inline(v)}</dd></div>" for k, v in pairs) + "</dl>"


def table(lines):
    """A header, the line of dashes and the rows, all with the same columns."""
    rows = [[cell.strip() for cell in line[1:-1].split("|")] for line in lines]
    framed = all(len(line) > 1 and line[0] == line[-1] == "|" for line in lines)
    if not framed or len(rows) < 3 or len(set(map(len, rows))) > 1 or not all(re.fullmatch("-{3,}", cell) for cell in rows[1]):
        raise ValueError("table not supported here: " + lines[0])
    head = "".join(f'<th scope="col">{inline(cell)}</th>' for cell in rows[0])
    body = "".join(f'<tr><th scope="row">{inline(first)}</th>' + "".join(f"<td>{inline(cell)}</td>" for cell in rest) + "</tr>"
                   for first, *rest in rows[2:])
    return f"<table><thead><tr>{head}</tr></thead><tbody>{body}</tbody></table>"


def document(markdown):
    blocks = [block.split("\n") for block in re.split(r"\n\s*\n", markdown.strip())]
    output = []
    for index, lines in enumerate(blocks):
        for line in lines:
            if UNKNOWN_LINE.search(line):
                raise ValueError("Markdown not supported here: " + line)
        if lines[0].startswith("#"):
            if len(lines) > 1:
                raise ValueError("text glued to a title: " + lines[1])
            output.append(heading(lines[0]))
        elif lines[0].startswith("- "):
            output.append(listing(lines))
        elif lines[0].startswith("|"):
            output.append(table(lines))
        elif index == 1 and all(": " in line for line in lines):
            output.append(facts(lines))
        elif any(line.startswith("- ") for line in lines):
            raise ValueError("list glued to text: " + lines[0])
        else:
            output.append(f"<p>{inline(' '.join(lines))}</p>")
    return "\n".join(output)
