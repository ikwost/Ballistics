import re
import yaml

with open('AGENTS.md', 'r', encoding='utf-8') as f:
    text = f.read()

# find sections
def get_section(regex_start, regex_end):
    m = re.search(f"{regex_start}(.*?)(?={regex_end})", text, re.DOTALL)
    if m:
        return m.group(1).strip()
    # try matching till end
    m = re.search(f"{regex_start}(.*)", text, re.DOTALL)
    if m:
        return m.group(1).strip()
    return ""

print("Sec 3.1 length:", len(get_section('### 3\.1', '### 3\.2')))
print("Sec 5 length:", len(get_section('## 5\.', '## 6\.')))
print("Sec 6 length:", len(get_section('## 6\.', '## 7\.')))
print("Sec 11 length:", len(get_section('## 11\.', '## 12\.')))

