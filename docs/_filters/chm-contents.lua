-- Write an HTML Help sitemap from the same Pandoc AST used for index.htm.
-- Keep one HTML topic; each navigation entry targets a real heading anchor.
local function escape_html(value)
  local out = {}
  for _, cp in utf8.codes(value) do
    if cp == 38 then
      out[#out + 1] = '&amp;'
    elseif cp == 34 then
      out[#out + 1] = '&quot;'
    elseif cp == 60 then
      out[#out + 1] = '&lt;'
    elseif cp == 62 then
      out[#out + 1] = '&gt;'
    elseif cp > 126 or cp < 32 then
      out[#out + 1] = string.format('&#%d;', cp)
    else
      out[#out + 1] = string.char(cp)
    end
  end
  return table.concat(out)
end

local function fragment(identifier)
  return (identifier:gsub('[^A-Za-z0-9_.~%-]', function(c)
    return string.format('%%%02X', string.byte(c))
  end))
end

local function emit_node(file, node)
  file:write('<LI><OBJECT type="text/sitemap">\n')
  file:write('  <param name="Name" value="', escape_html(node.title), '">\n')
  file:write('  <param name="Local" value="', escape_html(node.target), '">\n')
  file:write('</OBJECT>\n')
  if #node.children > 0 then
    file:write('<UL>\n')
    for _, child in ipairs(node.children) do
      emit_node(file, child)
    end
    file:write('</UL>\n')
  end
  file:write('</LI>\n')
end

function Pandoc(document)
  local path = pandoc.utils.stringify(document.meta['opendata-chm-contents-file'] or '')
  if path == '' then
    error('Missing HTML Help contents output path')
  end
  local depth = tonumber(pandoc.utils.stringify(document.meta['opendata-chm-contents-depth'] or '3'))
  if not depth or depth < 1 or depth > 6 or depth % 1 ~= 0 then
    error('HTML Help contents depth must be an integer from 1 to 6')
  end

  local root = {
    title = pandoc.utils.stringify(document.meta.title or 'OpenData'),
    target = 'index.htm',
    level = 0,
    children = {}
  }
  local stack = {root}

  document:walk({
    Header = function(header)
      if header.level > depth or header.identifier == '' or
          header.classes:includes('unlisted') then
        return nil
      end
      while #stack > 1 and stack[#stack].level >= header.level do
        table.remove(stack)
      end
      local node = {
        title = pandoc.utils.stringify(header.content),
        target = 'index.htm#' .. fragment(header.identifier),
        level = header.level,
        children = {}
      }
      local parent = stack[#stack]
      parent.children[#parent.children + 1] = node
      stack[#stack + 1] = node
      return nil
    end
  })

  local file = assert(io.open(path, 'wb'))
  file:write([[
<!DOCTYPE HTML PUBLIC "-//IETF//DTD HTML//EN">
<HTML>
<HEAD>
<meta name="GENERATOR" content="Microsoft&reg; HTML Help Workshop 4.1">
<!-- Sitemap 1.0 -->
</HEAD>
<BODY>
<OBJECT type="text/site properties">
  <param name="ImageType" value="Folder">
</OBJECT>
<UL>
]])
  emit_node(file, root)
  file:write('</UL>\n</BODY>\n</HTML>\n')
  assert(file:close())

  -- These are build inputs, not public document metadata.
  document.meta['opendata-chm-contents-file'] = nil
  document.meta['opendata-chm-contents-depth'] = nil
  return document
end
