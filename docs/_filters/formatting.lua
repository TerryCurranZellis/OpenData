-- Render simple rectangular tables as ruled longtables. Leave merged or
-- structurally complex tables to Pandoc rather than losing their content.
local function plain_row(row, n)
  if #row.cells ~= n then return false end
  for _, cell in ipairs(row.cells) do
    if cell.row_span ~= 1 or cell.col_span ~= 1 or #cell.contents > 1 then return false end
    if #cell.contents == 1 then
      local b = cell.contents[1]
      if b.t ~= 'Plain' and b.t ~= 'Para' then return false end
      local safe = true
      pandoc.walk_block(b, {
        Note = function() safe = false end,
        Image = function() safe = false end,
        RawInline = function() safe = false end,
        LineBreak = function() safe = false end,
        Strikeout = function() safe = false end
      })
      if not safe then return false end
    end
  end
  return true
end

function Table(tbl)
  if not FORMAT:match('latex') then return nil end
  local n = #tbl.colspecs
  if n == 0 or #tbl.caption.long > 0 or tbl.identifier ~= '' or #tbl.foot.rows > 0 then return nil end
  local heads, rows = tbl.head.rows, {}
  for _, body in ipairs(tbl.bodies) do
    if #body.head > 0 or body.row_head_columns ~= 0 then return nil end
    for _, row in ipairs(body.body) do table.insert(rows, row) end
  end
  for _, row in ipairs(heads) do if not plain_row(row, n) then return nil end end
  for _, row in ipairs(rows) do if not plain_row(row, n) then return nil end end
  local total, weights, columns = 0, {}, {}
  for i, spec in ipairs(tbl.colspecs) do
    weights[i] = spec[2] or 1 / n
    total = total + weights[i]
  end
  for i, spec in ipairs(tbl.colspecs) do
    local align = ({AlignRight='\\raggedleft', AlignCenter='\\centering'})[tostring(spec[1])] or '\\raggedright'
    columns[i] = string.format('>{%s\\arraybackslash}p{(\\linewidth - %d\\tabcolsep - %d\\arrayrulewidth) * \\real{%.8f}}', align, 2*n, n+1, weights[i]/total)
  end
  local out = {'\\begin{longtable}{|' .. table.concat(columns, '|') .. '|}', '\\hline'}
  local function emit(row, header, shade)
    if header then table.insert(out, '\\rowcolor{OpenDataNavy}')
    elseif shade then table.insert(out, '\\rowcolor{OpenDataGrey}') end
    local cells = {}
    for i, cell in ipairs(row.cells) do
      local value = pandoc.write(pandoc.Pandoc(cell.contents), 'latex'):gsub('%s+$', '')
      if header then value = '{\\color{white}\\bfseries ' .. value .. '}' end
      cells[i] = value
    end
    table.insert(out, table.concat(cells, ' & ') .. ' \\tabularnewline \\hline')
  end
  for _, row in ipairs(heads) do emit(row, true, false) end
  table.insert(out, '\\endhead')
  for i, row in ipairs(rows) do emit(row, false, i % 2 == 0) end
  table.insert(out, '\\end{longtable}')
  return pandoc.RawBlock('latex', table.concat(out, '\n'))
end
