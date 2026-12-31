"""Convert the project's Word documents to GitHub-flavored Markdown."""

import argparse
import json
import re
import subprocess
from hashlib import sha256
from pathlib import Path
from tempfile import TemporaryDirectory
from urllib.parse import unquote
from xml.etree import ElementTree
from zipfile import ZipFile


DOCS = Path(__file__).resolve().parent / "02-技术报告"
FIGURES = DOCS / "figures"
WORD = {"w": "http://schemas.openxmlformats.org/wordprocessingml/2006/main"}
FIGURE_NUMBER = re.compile(r"^图\s*(\d+-\d+)")


def pandoc(*args, input_text=None):
    return subprocess.run(
        ["pandoc", *map(str, args)], input=input_text, stdout=subprocess.PIPE,
        check=True, encoding="utf-8",
    ).stdout


def plain_text(node):
    if isinstance(node, list):
        return "".join(map(plain_text, node))
    if isinstance(node, dict):
        if node["t"] == "Str":
            return node["c"]
        if node["t"] in {"Space", "SoftBreak", "LineBreak"}:
            return " "
        return plain_text(node.get("c"))
    return ""


def cover_titles(source):
    # The Word reader keeps only one subtitle in metadata.
    with ZipFile(source) as archive:
        body = ElementTree.fromstring(archive.read("word/document.xml"))
        styles = ElementTree.fromstring(archive.read("word/styles.xml"))
    prefix = f"{{{WORD['w']}}}"
    names = {
        style.get(prefix + "styleId"): style_name.get(prefix + "val", "").lower()
        for style in styles.findall("w:style", WORD)
        if (style_name := style.find("w:name", WORD)) is not None
    }
    titles = []
    for paragraph in body.findall("./w:body/w:p", WORD):
        style = paragraph.find("./w:pPr/w:pStyle", WORD)
        name = names.get(style.get(prefix + "val"), "") if style is not None else ""
        if name.startswith("heading"):
            break
        if name in {"title", "subtitle"}:
            title = "".join(node.text or "" for node in paragraph.findall(".//w:t", WORD))
            if title.strip():
                titles.append({"t": "Para", "c": [{"t": "Strong", "c": [{"t": "Str", "c": title}]}]})
    return titles


def strip_word_toc(blocks):
    for index, block in enumerate(blocks):
        if re.sub(r"\s", "", plain_text(block)) == "目录":
            for first_heading in range(index + 1, len(blocks)):
                if blocks[first_heading]["t"] == "Header":
                    return blocks[:index] + blocks[first_heading:], index
    return blocks, None


def convert(source, check):
    target = source.with_suffix(".md")
    asset_dir = FIGURES / source.stem
    shared = {
        sha256(path.read_bytes()).digest(): path for path in sorted(FIGURES.glob("*"))
        if path.is_file()
    }
    assets = {}

    with TemporaryDirectory(prefix="elderpulse-docx-") as directory:
        tmp = Path(directory)
        doc = json.loads(pandoc(
            "-f", "docx+styles", "-t", "json", f"--extract-media={tmp.as_posix()}", source,
        ))
        blocks, toc_offset = strip_word_toc(doc["blocks"])
        titles = cover_titles(source)

        def normalize(value, caption=""):
            if isinstance(value, list):
                result = []
                for item in value:
                    normalized = normalize(item, caption)
                    result.extend(normalized if isinstance(normalized, list) else [normalized])
                return result
            if not isinstance(value, dict):
                return value
            kind = value["t"]
            content = value.get("c")
            if kind == "Figure":
                _, (_, figure_caption), image_blocks = content
                return normalize(image_blocks, plain_text(figure_caption)) + normalize(figure_caption)
            if kind == "Image":
                _, alt, (uri, title) = content
                image = Path(unquote(uri))
                if not image.is_absolute():
                    image = tmp / image
                data = image.read_bytes()
                digest = sha256(data).digest()
                label = (plain_text(alt) or caption).strip()
                number = FIGURE_NUMBER.match(label)
                stem = f"fig-{number[1]}" if number else f"image-{digest.hex()[:12]}"
                output = shared.get(digest, asset_dir / (stem + image.suffix.lower()))
                if output in assets and assets[output] != data:
                    output = asset_dir / (stem + "-" + digest.hex()[:8] + image.suffix.lower())
                assets[output] = data
                return {"t": kind, "c": [
                    ["", [], []], [{"t": "Str", "c": label or "插图"}],
                    [output.relative_to(target.parent).as_posix(), title],
                ]}
            if kind in {"Span", "Div"}:
                attr, body = content
                attrs = [pair for pair in attr[2] if pair[0] != "custom-style"]
                if not (attr[0] or attr[1] or attrs):
                    return normalize(body, caption)
                return {"t": kind, "c": [[attr[0], attr[1], attrs], normalize(body, caption)]}
            if content is not None:
                value["c"] = walk_content(content, caption)
            return value

        def walk_content(content, caption):
            if isinstance(content, dict):
                return normalize(content, caption)
            if isinstance(content, list):
                if all(isinstance(item, dict) for item in content):
                    return normalize(content, caption)
                return [walk_content(item, caption) for item in content]
            return content

        cleaned = titles[:]
        for index, block in enumerate(blocks):
            if index == toc_offset:
                cleaned.append({"t": "RawBlock", "c": ["html", "<!-- ELDERPULSE_TOC -->"]})
            following = plain_text(blocks[index + 1]).strip() if index + 1 < len(blocks) else ""
            cleaned.extend(normalize([block], following if FIGURE_NUMBER.match(following) else ""))
        doc["meta"] = {}
        doc["blocks"] = cleaned
        markdown = pandoc("-f", "json", "-t", "gfm", "--wrap=none", input_text=json.dumps(doc))
        if toc_offset is not None:
            template = tmp / "toc.gfm"
            template.write_text("$toc$\n", encoding="utf-8")
            toc = pandoc(
                "-f", "gfm", "-t", "gfm", "--wrap=none", "--toc", "--toc-depth=2",
                f"--template={template}", input_text=markdown,
            ).strip()
            markdown = markdown.replace("<!-- ELDERPULSE_TOC -->", "**目录**\n\n" + toc)

    changes = [path for path, data in assets.items() if not path.is_file() or path.read_bytes() != data]
    if not target.is_file() or target.read_text(encoding="utf-8") != markdown:
        changes.append(target)
    if not check:
        for path in changes:
            path.parent.mkdir(parents=True, exist_ok=True)
            if path == target:
                path.write_text(markdown, encoding="utf-8", newline="\n")
            else:
                path.write_bytes(assets[path])
    for path in changes:
        print(path.relative_to(DOCS.parent))
    return bool(changes)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true", help="Report out-of-date files without writing")
    args = parser.parse_args()
    changed = [convert(path, args.check) for path in sorted(DOCS.glob("*.docx")) if not path.name.startswith("~$")]
    return int(args.check and any(changed))


if __name__ == "__main__":
    raise SystemExit(main())
