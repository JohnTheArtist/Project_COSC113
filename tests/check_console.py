from fixtures import prepare_fixture
"""Console regression checks. Compile and run only in temporary directories."""
from pathlib import Path
import os
import shutil
import subprocess
import tempfile
from datetime import date, timedelta

ROOT = Path(__file__).resolve().parents[1]
JDK = Path('/Library/Java/JavaVirtualMachines/temurin-25.jdk/Contents/Home/bin')
passed = 0

def run(folder, commands):
    result = subprocess.run([str(JDK/'java'), '-cp', str(classes), 'Main'],
                            cwd=folder, input=commands, text=True, capture_output=True, timeout=8)
    assert result.returncode == 0, result.stderr
    assert not result.stderr, result.stderr
    return result.stdout

def login(commands, user='admin', password='Admin113!'):
    return user+'\n'+password+'\n'+commands

def contains(output, *texts):
    for text in texts:
        assert text in output, 'Missing: '+text+'\n'+output

def fixture(folder):
    for p in ROOT.glob('*.txt'):
        if p.name != 'REVISION_ET_DEMO.txt': shutil.copyfile(p, folder/p.name)

def check(name, action):
    global passed
    with tempfile.TemporaryDirectory(prefix='bowie-test-') as tmp:
        folder = Path(tmp)
        fixture(folder)
        prepare_fixture(folder)
        try: action(folder)
        except Exception as e: raise AssertionError(name+': '+str(e)) from e
    passed += 1
    print('PASS', name)

def snapshot(folder):
    return {p.name:p.read_bytes() for p in folder.glob('*.txt')}

def readonly(folder, commands, *texts):
    before = snapshot(folder)
    output = run(folder, commands)
    contains(output, *texts)
    assert snapshot(folder) == before, 'Unexpected data modification'

def removal(folder):
    contains(run(folder, login('3\n4\nS002\nC001\nYES\n0\n0\n')), 'Membership removed and saved.')
    assert (folder/'memberships.txt').read_text() == 'S001|C001\nS001|C002\n'
    contains(run(folder, login('3\n2\nC001\n0\n0\n')), 'Total members: 1')

def failed_removal(folder):
    (folder/'memberships.txt').chmod(0o444)
    readonly(folder, login('3\n4\nS002\nC001\nYES\n2\nC001\n0\n0\n'),
             'The membership was not removed.', 'Total members: 2')

def assigned_removal(folder):
    contains(run(folder, login('7\n5\nofficer\nC001\n0\n3\n4\nS001\nC001\nYES\n0\n0\n')),
             'Assignment removed and saved.', 'Membership removed and saved.')
    contains(run(folder, login('8\n0\n', 'officer', 'Officer113!')), 'Assignments: 0')

def faculty_accounts(folder):
    contains(run(folder, login('6\n3\nF003\nNew Faculty\n4\nF003\nUpdated Faculty\n0\n7\n2\nnewmentor\nDemo113!\nMENTOR\nF003\n4\nnewmentor\nC003\n0\n0\n')),
             'Faculty added and saved.', 'Faculty updated and saved.', 'Account added and saved.', 'Assignment added and saved.')
    contains(run(folder, login('8\n0\n','newmentor','Demo113!')), 'C003 - Bulldog Soccer Club')

def role_change(folder):
    contains(run(folder, login('7\n7\nmember\nOFFICER\n4\nmember\nC001\n0\n0\n')),
             'Role updated and saved.', 'Assignment added and saved.')
    contains(run(folder, login('8\n0\n','member','Member113!')), 'Signed in: member | OFFICER', 'Assignments: 1')

def password_change(folder):
    contains(run(folder, login('7\n3\nmember\nChanged113!\n0\n0\n')), 'Password updated and saved.')
    contains(run(folder, login('0\n','member','Member113!')), 'Invalid username or password.')
    contains(run(folder, login('0\n','member','Changed113!')), 'Signed in: member | MEMBER')

def failed_account_write(folder):
    (folder/'users.txt').chmod(0o444)
    readonly(folder, login('7\n3\nmember\nChanged113!\n7\nmember\nOFFICER\n2\nnew\nDemo113!\nMEMBER\nS003\n0\nL\nmember\nMember113!\n0\n'),
             'Password was not changed.', 'Role was not changed.', 'Account was not added.', 'Signed in: member | MEMBER')

def failed_assignment_write(folder):
    (folder/'club_assignments.txt').chmod(0o444)
    readonly(folder, login('7\n4\nmentor\nC003\n5\nmentor\nC001\n6\n0\n0\n'),
             'Assignment was not added.', 'Assignment was not removed.', 'Assignments: 3')

def member_registration(folder):
    contains(run(folder, login('5\n1\nA003\n4\n0\n0\n','member','Member113!')),
             'Activity registration added and saved.', 'A003')
    assert 'S002|A003|REGISTERED' in (folder/'activity_registrations.txt').read_text()
    contains(run(folder, login('5\n5\nA003\nYES\n0\n0\n','member','Member113!')), 'Registration cancelled and saved.')
    assert 'S002|A003' not in (folder/'activity_registrations.txt').read_text()

def upcoming(folder):
    today = date.today()
    with (folder/'activities.txt').open('a') as f:
        for i, delta in enumerate([-1,0,1]):
            f.write(f'T{i}|C001|FILTER_{i}|{today+timedelta(days=delta)}|R001|2|05:00|06:00\n')
    output=run(folder, login('9\n0\n','member','Member113!'))
    contains(output,'FILTER_1','FILTER_2')
    assert 'FILTER_0' not in output

def malformed(folder, filename, data):
    (folder/filename).write_text(data)
    readonly(folder, login('0\n'), 'Startup stopped.')

def missing(folder, filename):
    (folder/filename).unlink()
    readonly(folder, login('0\n'), 'Startup stopped.')

def activity_roundtrip(folder):
    contains(run(folder, login('4\n3\nA004\nC001\nWorkshop\n2028-02-29\nR001\n08:00\n09:00\n2\n4\nA004\nUpdated Workshop\n2028-03-01\nR002\n08:00\n09:00\n2\n0\n5\n1\nS003\nA004\n2\nS003\nA004\n1\n0\n0\n')),
             'Activity added and saved.', 'Activity updated and saved.', 'Attendance saved: PRESENT')
    contains(run(folder, login('5\n3\nA004\n0\n0\n')), 'Updated Workshop', 'Present: 1','Available places: 1')

def registration_rollback(folder):
    (folder/'activity_registrations.txt').chmod(0o444)
    readonly(folder, login('5\n1\nS003\nA001\n2\nS001\nA001\n1\n5\nS002\nA001\nYES\n3\nA001\n0\n0\n'),
             'The activity registration was not added.', 'Attendance was not changed.',
             'The registration was not cancelled.', 'Registered participants: 2', 'Present: 0')

def full_activity(folder):
    p=folder/'activities.txt';p.write_text(p.read_text().replace('|R001|20|','|R001|2|'))
    readonly(folder, login('5\n1\nS003\nA001\n0\n0\n'), 'This activity is full.')

def existing_crud(folder):
    contains(run(folder, login('1\n3\nC004\nNew Club\n4\nC004\nUpdated Club\n0\n2\n3\nS004\nNew Student\n4\nS004\nUpdated Student\n0\n3\n1\nS004\nC004\n0\n0\n')),
             'Club added and saved.', 'Student updated and saved.', 'Membership added and saved.')
    contains(run(folder, login('3\n2\nC004\n0\n0\n')), 'Updated Club','Updated Student')

def full_accounts(folder):
    (folder/'users.txt').write_text('admin|Admin113!|ADMIN|-\n'+''.join(f'admin{i}|x|ADMIN|-\n' for i in range(199)))
    (folder/'club_assignments.txt').write_text('')
    readonly(folder,login('7\n2\n0\n0\n'),'The user array is full.')

def full_memberships(folder, overflow=False):
    (folder/'students.txt').write_text(''.join(f'S{i:03}|Student {i}\n' for i in range(1,101)))
    (folder/'clubs.txt').write_text(''.join(f'C{i:03}|Club {i}\n' for i in range(1,101)))
    data=''.join(f'S{s:03}|C{c:03}\n' for s in range(1,101) for c in range(1,11))
    if overflow: data+='S001|C011\n'
    (folder/'memberships.txt').write_text(data)
    readonly(folder,login('3\n1\n0\n0\n'),'Startup stopped.' if overflow else 'The membership array is full.')

def full_assignments(folder, overflow=False):
    (folder/'clubs.txt').write_text(''.join(f'C{i:03}|Club {i}\n' for i in range(1,101)))
    (folder/'faculty.txt').write_text(''.join(f'F{i:03}|Faculty {i}\n' for i in range(1,12)))
    (folder/'users.txt').write_text('admin|Admin113!|ADMIN|-\n'+''.join(f'm{i}|x|MENTOR|F{i:03}\n' for i in range(1,12)))
    data=''.join(f'm{m}|C{c:03}\n' for m in range(1,11) for c in range(1,101))
    if overflow: data+='m11|C001\n'
    (folder/'club_assignments.txt').write_text(data)
    readonly(folder,login('7\n4\nm11\nC001\n0\n0\n'),'Startup stopped.' if overflow else 'Assignment array is full.')

def full_registrations(folder, overflow=False):
    (folder/'students.txt').write_text(''.join(f'S{i:03}|Student {i}\n' for i in range(1,101)))
    (folder/'locations.txt').write_text((folder/'locations.txt').read_text().replace('Library Room 101|30', 'Library Room 101|100'))
    (folder/'activities.txt').write_text(''.join(f'A{i:03}|C001|Activity {i}|2028-01-{i:02}|R001|100|08:00|09:00\n' for i in range(1,12)))
    data=''.join(f'S{s:03}|A{a:03}|REGISTERED\n' for s in range(1,101) for a in range(1,11))
    if overflow: data+='S001|A011|REGISTERED\n'
    (folder/'activity_registrations.txt').write_text(data)
    readonly(folder,login('5\n1\n0\n0\n'),'Startup stopped.' if overflow else 'The registration array is full.')

def existing_rollback(folder):
    for name in ['clubs','students','faculty','activities']: (folder/(name+'.txt')).chmod(0o444)
    readonly(folder,login('1\n3\nC004\nClub\n4\nC001\nChanged\n0\n2\n3\nS004\nStudent\n4\nS001\nChanged\n0\n6\n3\nF003\nFaculty\n4\nF001\nChanged\n0\n4\n3\nA004\nC001\nTitle\n2028-01-01\nR001\n08:00\n09:00\n10\n4\nA001\nChanged\n2028-01-01\nR001\n08:00\n09:00\n20\n0\n0\n'),
             'The club was not added.', 'The club name was not changed.',
             'The student was not added.', 'The student name was not changed.',
             'The faculty was not added.', 'The faculty name was not changed.',
             'The activity was not added.', 'Activity changes were cancelled.')

with tempfile.TemporaryDirectory(prefix='bowie-classes-') as tmp:
    classes=Path(tmp)
    result=subprocess.run([str(JDK/'javac'),'-Xlint:all','-d',str(classes)]+[str(p) for p in (ROOT/'src').glob('*.java')],capture_output=True,text=True)
    assert result.returncode == 0 and not result.stderr, result.stderr
    check('login case rules and retry',lambda p: readonly(p,'admin\nwrong\nADMIN\nAdmin113!\n0\n','Invalid username or password.','Signed in: admin | ADMIN'))
    check('logout clears administrator privileges',lambda p: readonly(p,login('L\nmember\nMember113!\n1\n2\n3\n6\n7\n0\n'),'Signed in: member | MEMBER','Access denied.'))
    check('remove membership and reload',removal)
    check('membership rollback after save failure',failed_removal)
    check('assigned officer cannot be removed first',lambda p: readonly(p,login('3\n4\nS001\nC001\n0\n0\n'), 'Remove the officer assignment'))
    check('unassign then remove officer membership',assigned_removal)
    check('officer cannot modify another club',lambda p: readonly(p,login('4\n3\nAX\nC003\n4\nA003\n0\n3\n4\nS001\nC002\n0\n0\n','officer','Officer113!'),'Access denied.'))
    check('officer cannot record attendance in another club',lambda p: readonly(p,login('5\n2\nS001\nA002\n0\n0\n','officer','Officer113!'),'Access denied.'))
    check('mentor sees two assignments and allowed report',lambda p: readonly(p,login('8\n5\n3\nA001\n3\nA003\n0\n0\n','mentor','Mentor113!'),'Assignments: 2','Registered participants: 2','Access denied.'))
    check('mentor cannot mutate attendance or activities',lambda p: readonly(p,login('4\n3\n4\n0\n5\n1\n2\n5\n0\n0\n','mentor','Mentor113!'),'Access denied.'))
    check('member cannot enter reports or attendance',lambda p: readonly(p,login('5\n2\n3\n0\n0\n','member','Member113!'),'Access denied.'))
    check('member registers and cancels own identity',member_registration)
    check('faculty and mentor account persistence',faculty_accounts)
    check('promote member and assign officer',role_change)
    check('password persistence',password_change)
    check('account writes roll back',failed_account_write)
    check('assignment writes roll back',failed_assignment_write)
    check('cannot demote assigned officer',lambda p: readonly(p,login('7\n7\nofficer\nMEMBER\n0\n0\n'),'Remove this officer'))
    check('duplicate username and duplicate person',lambda p: readonly(p,login('7\n2\nADMIN\n2\nextra\nDemo113!\nMEMBER\nS002\n0\n0\n'),'duplicate username','already has an account'))
    check('invalid account role and unknown faculty',lambda p: readonly(p,login('7\n2\nx\nDemo113!\nINVALID\n2\nx\nDemo113!\nMENTOR\nF999\n0\n0\n'),'Invalid role.','Person not found.'))
    check('officer must be a club member',lambda p: readonly(p,login('7\n4\nofficer\nC003\n0\n0\n'),'membership first.'))
    check('duplicate assignment',lambda p: readonly(p,login('7\n4\nmentor\nC001\n0\n0\n'),'Duplicate assignment.'))
    check('upcoming excludes past and includes today',upcoming)
    check('existing club and student operations',existing_crud)
    check('activity and attendance persistence',activity_roundtrip)
    check('registration add update delete rollback',registration_rollback)
    check('per-activity capacity',full_activity)
    check('duplicate registration',lambda p: readonly(p,login('5\n1\nS001\nA001\n0\n0\n'),'already registered'))
    check('bad calendar date',lambda p: readonly(p,login('4\n3\nAX\nC001\nInvalid Date\n2027-02-29\n0\n0\n'),'Invalid calendar date.'))
    check('non-numeric capacity',lambda p: readonly(p,login('4\n3\nAX\nC001\nTitle\n2028-01-01\nR001\n08:00\n09:00\nabc\n0\n0\n'),'positive whole number'))
    check('blank and delimiter input',lambda p: readonly(p,login('1\n3\n\n3\nbad|id\n0\n0\n'),'ID cannot be empty or contain |.'))
    check('EOF at login',lambda p: readonly(p,'admin\n','Goodbye!'))
    check('EOF during addition',lambda p: readonly(p,login('7\n2\nnew\n'),'Goodbye!'))
    for filename in ['clubs.txt','students.txt','faculty.txt','memberships.txt','activities.txt','activity_registrations.txt','users.txt','club_assignments.txt']:
        check('missing '+filename,lambda p,n=filename: missing(p,n))
    invalid=[('users.txt','admin|x|ROOT|-\n'),('users.txt','admin|x|ADMIN|-\nADMIN|y|ADMIN|-\n'),
             ('users.txt','member|x|MEMBER|S999\n'),('club_assignments.txt','mentor|C999\n'),
             ('club_assignments.txt','officer|C003\n'),('club_assignments.txt','mentor|C001\nmentor|C001\n'),
             ('memberships.txt','S999|C001\n'),('activities.txt','X|C001|Title|2027-02-29|R001|1|08:00|09:00\n'),
             ('activity_registrations.txt','S001|A001|UNKNOWN\n'),('faculty.txt','F001|One\nf001|Two\n')]
    for i,(filename,data) in enumerate(invalid):
        check('invalid data '+str(i)+' '+filename,lambda p,n=filename,d=data: malformed(p,n,d))
    check('club array limit',lambda p: malformed(p,'clubs.txt',''.join(f'C{i}|Club {i}\n' for i in range(101))))
    check('reserved login name rejected', lambda p: readonly(p, login('7\n2\n0\n0\n0\n'), 'Invalid or duplicate username.'))
    check('reserved login name in file rejected', lambda p: malformed(p,'users.txt','0|x|ADMIN|-\n'))
    check('duplicate student identity in file rejected', lambda p: malformed(p,'users.txt','admin|x|ADMIN|-\na|x|MEMBER|S001\nb|x|OFFICER|S001\n'))
    check('missing administrator rejected', lambda p: malformed(p,'users.txt','member|x|MEMBER|S002\n'))
    check('account array full',full_accounts)
    check('account file array overflow',lambda p: malformed(p,'users.txt',''.join(f'admin{i}|x|ADMIN|-\n' for i in range(201))))
    check('membership array full',full_memberships)
    check('membership file overflow',lambda p: full_memberships(p,True))
    check('assignment array full',full_assignments)
    check('assignment file overflow',lambda p: full_assignments(p,True))
    check('registration array full',full_registrations)
    check('registration file overflow',lambda p: full_registrations(p,True))
    check('existing record writes roll back',existing_rollback)
    check('membership removal cancellation',lambda p: readonly(p,login('3\n4\nS002\nC001\nNO\n0\n0\n'),'Removal cancelled.'))
    check('negative capacity rejected',lambda p: readonly(p,login('4\n3\nAX\nC001\nTitle\n2028-01-01\nR001\n08:00\n09:00\n-1\n0\n0\n'),'Capacity must be positive.'))
    check('capacity integer overflow rejected',lambda p: readonly(p,login('4\n3\nAX\nC001\nTitle\n2028-01-01\nR001\n08:00\n09:00\n999999999999\n0\n0\n'),'positive whole number'))
print(f'\n{passed} checks passed; original project data was not modified.')
