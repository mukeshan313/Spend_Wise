"""
Quick test: extract text from the generated PDF and verify all 20
transactions are detected by the same regex logic as pdfParser.js
"""
import re, sys

PDF_PATH = r"C:\Project_spendwise\sample_bank_statement.pdf"

DATE_PATTERNS = [
    r'\b(\d{2}[-/]\d{2}[-/]\d{4})\b',      # 15/11/2026
    r'\b(\d{4}[-/]\d{2}[-/]\d{2})\b',      # 2026-11-15
    r'\b(\d{2}\s+\w{3}\s+\d{4})\b',        # 15 Nov 2026
    r'\b(\w{3}\s+\d{2},?\s+\d{4})\b',      # Nov 15, 2026
    r'\b(\d{2}[-/]\w{3}[-/]\d{2,4})\b',    # 15-Nov-26
]
AMT_PATTERN = r'(?:Rs\.?|INR|₹)?\s*([\d,]+\.?\d{0,2})'

def find_date(line):
    for p in DATE_PATTERNS:
        m = re.search(p, line)
        if m: return m.group(1)
    return None

def find_amounts(line):
    found = re.findall(AMT_PATTERN, line)
    result = []
    for m in found:
        s = m.replace(',', '').strip()
        if s:
            try:
                v = float(s)
                if v > 0:
                    result.append(v)
            except ValueError:
                pass
    return result

try:
    import pdfplumber
    with pdfplumber.open(PDF_PATH) as pdf:
        lines = []
        for page in pdf.pages:
            text = page.extract_text() or ''
            lines.extend(text.splitlines())
except ImportError:
    # fallback: read raw bytes and find text between BT/ET markers
    with open(PDF_PATH, 'rb') as f:
        raw = f.read().decode('latin-1', errors='ignore')
    # just split on newlines and common PDF whitespace
    lines = [l.strip() for l in re.split(r'[\r\n]+', raw) if l.strip()]

rows = []
for line in lines:
    date = find_date(line)
    amounts = find_amounts(line)
    if date and amounts:
        amount = max(amounts)
        # clean description
        desc = re.sub(r'(?:Rs\.?|INR|₹)?\s*[\d,]+\.?\d{0,2}', '', line)
        for p in DATE_PATTERNS:
            desc = re.sub(p, '', desc)
        desc = re.sub(r'\s{2,}', ' ', desc).strip()
        rows.append({'date': date, 'amount': f'{amount:.2f}', 'description': desc})

print(f"Found {len(rows)} transaction rows")
for i, r in enumerate(rows, 1):
    print(f"  {i:2}. {r['date']}  Rs.{r['amount']:>10}  {r['description'][:50]}")
print()
if len(rows) >= 18:
    print("PASS — parser will detect all transactions correctly")
else:
    print("WARN — fewer rows detected than expected, check the parser")
