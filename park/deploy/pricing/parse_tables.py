"""Dump every table of the Bailian pricing page as rows of cell text, with the nearest heading."""
import json
import sys
from html.parser import HTMLParser


class P(HTMLParser):
    def __init__(self):
        super().__init__()
        self.tables, self.heading, self.in_h = [], "", False
        self.stack, self.cell, self.row = [], None, None

    def handle_starttag(self, tag, attrs):
        if tag in ("h1", "h2", "h3", "h4"):
            self.in_h, self.heading = True, ""
        elif tag == "table":
            self.stack.append({"heading": self.heading.strip(), "rows": []})
        elif tag == "tr" and self.stack:
            self.row = []
        elif tag in ("td", "th") and self.row is not None:
            span = dict(attrs).get("rowspan")
            self.cell = {"t": "", "rowspan": int(span) if span and span.isdigit() else 1}

    def handle_endtag(self, tag):
        if tag in ("h1", "h2", "h3", "h4"):
            self.in_h = False
        elif tag in ("td", "th") and self.cell is not None and self.row is not None:
            self.row.append(self.cell)
            self.cell = None
        elif tag == "tr" and self.row is not None and self.stack:
            self.stack[-1]["rows"].append(self.row)
            self.row = None
        elif tag == "table" and self.stack:
            self.tables.append(self.stack.pop())

    def handle_data(self, data):
        if self.in_h:
            self.heading += data
        if self.cell is not None:
            self.cell["t"] += data


def expand(rows):
    """Fill rowspan cells down so every row is self-contained."""
    out, carry = [], {}
    for r in rows:
        cells, i, col = [], 0, 0
        while i < len(r) or col in carry:
            if col in carry:
                text, left = carry[col]
                cells.append(text)
                carry[col] = (text, left - 1)
                if left - 1 == 0:
                    del carry[col]
            else:
                c = r[i]
                i += 1
                t = " ".join(c["t"].split())
                cells.append(t)
                if c["rowspan"] > 1:
                    carry[col] = (t, c["rowspan"] - 1)
            col += 1
        out.append(cells)
    return out


p = P()
p.feed(open(sys.argv[1], encoding="utf-8").read())
tables = [{"heading": t["heading"], "rows": expand(t["rows"])} for t in p.tables]
json.dump(tables, open(sys.argv[2], "w", encoding="utf-8"), ensure_ascii=False, indent=0)
print(len(tables), "tables")
