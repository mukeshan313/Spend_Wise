import { readFileSync } from 'fs'
import * as pdfjsLib from '../frontend/node_modules/pdfjs-dist/legacy/build/pdf.mjs'

const PDF_PATH = 'C:\\Project_spendwise\\sample_bank_statement.pdf'

const DATE_PATTERNS = [
  /\b(\d{2}[-/]\d{2}[-/]\d{4})\b/,
  /\b(\d{4}[-/]\d{2}[-/]\d{2})\b/,
  /\b(\d{2}\s+\w{3}\s+\d{4})\b/,
  /\b(\w{3}\s+\d{2},?\s+\d{4})\b/,
  /\b(\d{2}[-/]\w{3}[-/]\d{2,4})\b/,
]

function extractDate(text) {
  for (const pat of DATE_PATTERNS) {
    const m = text.match(pat)
    if (m) return m[1]
  }
  return null
}

function extractAmounts(text) {
  const nums = []
  const re = /(?:Rs\.?|INR|₹)?\s*([\d,]+\.?\d{0,2})/g
  let m
  while ((m = re.exec(text)) !== null) {
    const s = m[1].replace(/,/g, '')
    const val = parseFloat(s)
    if (val > 0 && val < 10_000_000) nums.push(val)
  }
  return nums
}

async function run() {
  const data = readFileSync(PDF_PATH)
  const pdf = await pdfjsLib.getDocument({ data }).promise
  console.log(`Pages: ${pdf.numPages}`)

  const lines = []
  for (let p = 1; p <= pdf.numPages; p++) {
    const page = await pdf.getPage(p)
    const content = await page.getTextContent()
    const byY = {}
    for (const item of content.items) {
      const y = Math.round(item.transform[5] / 2) * 2
      if (!byY[y]) byY[y] = []
      byY[y].push(item.str)
    }
    Object.keys(byY)
      .sort((a, b) => Number(b) - Number(a))
      .forEach(y => {
        const line = byY[y].join(' ').trim()
        if (line) lines.push(line)
      })
  }

  const rows = []
  for (const line of lines) {
    const date = extractDate(line)
    const amounts = extractAmounts(line)
    if (!date || amounts.length === 0) continue
    const amount = Math.max(...amounts).toFixed(2)
    let desc = line
      .replace(/(?:Rs\.?|INR|₹)?\s*[\d,]+\.?\d{0,2}/g, '')
      .replace(/\d{2}[-/]\d{2}[-/]\d{4}/g, '')
      .replace(/\d{4}[-/]\d{2}[-/]\d{2}/g, '')
      .replace(/\s{2,}/g, ' ').trim()
    rows.push({ date, amount, description: desc })
  }

  console.log(`\nTransactions found: ${rows.length}`)
  rows.forEach((r, i) => {
    console.log(`  ${String(i+1).padStart(2,'0')}. ${r.date}  Rs.${r.amount.padStart(10)}  ${r.description.slice(0,50)}`)
  })
  console.log(rows.length >= 18 ? '\n✅ PASS — all transactions detected' : '\n⚠ WARN — fewer than expected')
}

run().catch(console.error)
