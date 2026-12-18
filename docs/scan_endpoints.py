"""Count endpoints by auth check, per git revision. Usage: python scan.py <rev>"""
import re, subprocess, sys
rev = sys.argv[1]
files = subprocess.run(['git', 'ls-tree', '-r', '--name-only', rev, 'src/main/java'], capture_output=True, text=True).stdout.split()
total = none = optional = 0
none_list = []
for f in files:
    if not f.endswith('.java'): continue
    s = subprocess.run(['git', 'show', f'{rev}:{f}'], capture_output=True, text=True, encoding='utf-8').stdout
    s = '\n'.join(l for l in s.split('\n') if not l.strip().startswith('//'))
    if '@RestController' not in s: continue
    base = re.search(r'@RequestMapping\("([^"]*)"\)', s); base = base.group(1) if base else ''
    for m in re.finditer(r'@(Get|Post|Put|Delete|Patch)Mapping(?:\(([^)]*)\))?', s):
        path = re.search(r'"([^"]*)"', m.group(2) or ''); path = path.group(1) if path else ''
        i = s.index('(', s.index('public', m.end()))
        d = 0
        while True:
            if s[i] == '(': d += 1
            elif s[i] == ')':
                d -= 1
                if d == 0: break
            i += 1
        sig = s[m.start():i]
        total += 1
        if 'Authorization' not in sig:
            none += 1; none_list.append(f'{m.group(1).upper():6} {base}{path}')
        elif 'required = false' in sig:
            optional += 1
print(f'{rev}: endpoints={total} no_auth_header={none} optional_header={optional}')
for x in sorted(none_list): print('   ', x)
