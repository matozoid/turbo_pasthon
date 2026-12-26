# Makes tests/windows/expected.out from what run.sh prints under Wine (file $1), with
# what Windows itself gives differently, as CI's Windows job showed: its own error
# messages, `cmd`'s line ends, ICU's time zones (Wine has no ICU), a stack overflow's
# panic (Wine ends the program first) and Git Bash's 130 for a program ended by Ctrl-C.
import sys
t = open(sys.argv[1], newline='').read()
def once(old, new):
    global t
    assert t.count(old) == 1, old
    t = t.replace(old, new)
for wine, windows in [
    (': File not found\n', ': The system cannot find the file specified\n'),
    (': Path not found\n', ': The system cannot find the path specified\n'),
    (': Access denied\n', ': Access is denied\n'),
    (': File already exists\n', ': Cannot create a file when that file already exists\n'),
]:
    t = t.replace(wine, windows)
if 'hello from cmd\r\n' not in t:
    once('hello from cmd\n', 'hello from cmd\r\n')
once('exit 53\n', '''2026-07-15T14:00+02:00[Europe/Amsterdam]
2026-11-10T09:30+01:00[Europe/Amsterdam]
2026-12-10T23:42+01:00[Europe/Amsterdam]
true
true
Etc/UTC
exit 0
''')
once('Ctrl-C without a Signals ends the program\nexit 58\n', 'Ctrl-C without a Signals ends the program\nexit 130\n')
lines = t.split('\n')
i = lines.index('exit 130')
for _ in range(3):  # in the main thread, in another one, and in a `calm`
    j = i + 1
    while not lines[j].startswith('exit '):
        j += 1
    lines[i + 1:j + 1] = ['panic P0013: stack overflow', 'exit 70']
    i += 2
open('tests/windows/expected.out', 'w', newline='').write('\n'.join(lines))
