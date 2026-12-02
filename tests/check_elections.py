from fixtures import prepare_fixture
"""Election lifecycle, eligibility, snapshot integrity and output privacy checks."""
from pathlib import Path
import subprocess
import tempfile
import shutil
ROOT=Path(__file__).resolve().parents[1]
JDK=Path('/Library/Java/JavaVirtualMachines/temurin-25.jdk/Contents/Home/bin')
passed=0

def run(p,commands,user='admin',password='Admin113!'):
    r=subprocess.run([str(JDK/'java'),'-cp',str(classes),'Main'],cwd=p,
        input=user+'\n'+password+'\n'+commands,text=True,capture_output=True,timeout=12)
    assert r.returncode==0 and not r.stderr,r.stderr
    return r.stdout

def has(output,*texts):
    for text in texts: assert text in output,'Missing '+text+'\n'+output

def snapshot(p): return {f.name:f.read_bytes() for f in p.glob('*.txt')}

def readonly(p,commands,*texts,user='admin',password='Admin113!'):
    before=snapshot(p);out=run(p,commands,user,password)
    has(out,*texts);assert snapshot(p)==before,'Unexpected data modification'
    return out

def check(name,action):
    global passed
    with tempfile.TemporaryDirectory(prefix='bowie-election-') as tmp:
        p=Path(tmp)
        for f in ROOT.glob('*.txt'):
            if f.name!='REVISION_ET_DEMO.txt': shutil.copyfile(f,p/f.name)
        prepare_fixture(p)
        try:action(p)
        except Exception as e:raise AssertionError(name+': '+str(e)) from e
    passed+=1;print('PASS',name)

def open_sample(p):has(run(p,'13\n9\nE001\n0\n0\n'),'Voting opened.')
def vote(p,position='P001',candidate='CA001',user='member',password='Member113!'):
    return run(p,f'13\n3\nE001\n{position}\n{candidate}\nYES\n0\n0\n',user,password)

def lifecycle(p):
    commands='13\n5\nEX\nC001\nNew election\n6\nEX\nUpdated election\n7\nEX\nPX\nPresident\n8\nPX\nCX\nS001\n8\nPX\nCY\nS002\n9\nEX\n0\n0\n'
    has(run(p,commands,'officer','Officer113!'),'Draft election saved.','Election title saved.','Position added and saved.','Candidate added and saved.','Voting opened.')
    has(run(p,'13\n3\nEX\nPX\nCX\nYES\n0\n0\n','member','Member113!'),'Vote saved.')
    readonly(p,'13\n4\nEX\n0\n0\n','Results are unavailable')
    has(run(p,'13\n10\nEX\nYES\n0\n0\n','officer','Officer113!'),'Voting closed.')
    out=readonly(p,'13\n4\nEX\n0\n0\n','Total votes: 1','Winner: Alex Carter',user='member',password='Member113!')
    assert 'S002' not in out and 'V|' not in out
    records=(p/'elections.txt').read_text().splitlines()
    markers=[line for line in records if line.startswith('V|')]
    assert all(len(line.split('|'))==3 for line in markers)
    assert 'V|PX|S002' in markers
    assert not any('CX' in line or 'CY' in line for line in markers)

def duplicate(p):
    open_sample(p);has(vote(p),'Vote saved.')
    readonly(p,'13\n3\ne001\np001\n0\n0\n','already voted',user='member',password='Member113!')
    has(vote(p,'P002','CA003'),'Vote saved.')
    assert 'V|P001|S002' in (p/'elections.txt').read_text() and 'V|P002|S002' in (p/'elections.txt').read_text()

def removal_readdition(p):
    open_sample(p);has(vote(p),'Vote saved.')
    has(run(p,'3\n4\nS002\nC001\nYES\n0\n0\n'),'Membership removed and saved.')
    readonly(p,'13\n3\nE001\n0\n0\n','Access denied.',user='member',password='Member113!')
    has(run(p,'3\n1\nS002\nC001\n0\n0\n'),'Membership added and saved.')
    readonly(p,'13\n3\nE001\nP001\n0\n0\n','already voted',user='member',password='Member113!')

def rollback_vote(p):
    open_sample(p);(p/'elections.txt').chmod(0o444)
    readonly(p,'13\n3\nE001\nP001\nCA001\nYES\n3\nE001\nP001\nCA002\nYES\n0\n0\n','Vote was not saved.',user='member',password='Member113!')
    (p/'elections.txt').chmod(0o644)
    has(vote(p),'Vote saved.')
    has(run(p,'13\n10\nE001\nYES\n4\nE001\n0\n0\n'),'Total votes: 1')

def rollback_setup(p):
    (p/'elections.txt').chmod(0o444)
    readonly(p,'13\n5\nEX\nC001\nNew\n6\nE001\nChanged\n7\nE001\nPX\nOther\n8\nP002\nCX\nS001\n9\nE001\n2\nE001\n0\n0\n',
        'Election was not added.','Election title was not changed.','Position was not added.','Candidate was not added.','Voting was not opened.','Computer Science officer election | DRAFT')

def rollback_close(p):
    (p/'elections.txt').chmod(0o444)
    readonly(p,'13\n10\nE002\nYES\n4\nE002\n0\n0\n','Voting was not closed.','Results are unavailable')
    (p/'elections.txt').chmod(0o644)
    has(run(p,'13\n3\nE002\nP003\nCA004\nYES\n0\n0\n','officer','Officer113!'),'Vote saved.')

def setup_incomplete(p):
    has(run(p,'13\n5\nEX\nC001\nTest\n9\nEX\n7\nEX\nPX\nPresident\n9\nEX\n0\n0\n'),
        'Add at least one position','Each position needs at least one candidate.')

def departed_candidate(p):
    has(run(p,'3\n4\nS002\nC001\nYES\n0\n0\n'),'Membership removed')
    readonly(p,'13\n9\nE001\n0\n0\n','All candidates must still be club members')

def unassigned_member(p):
    with (p/'users.txt').open('a') as f:f.write('outsider|Demo113!|MEMBER|S003\n')
    out=readonly(p,'13\n1\n2\nE002\n3\nE002\n4\nE003\n0\n0\n','Visible elections: 0','Access denied.',user='outsider',password='Demo113!')
    assert 'CA004 - ' not in out

def open_privacy(p):
    open_sample(p);has(vote(p),'Vote saved.')
    for user,password in [('admin','Admin113!'),('mentor','Mentor113!'),('officer','Officer113!'),('member','Member113!')]:
        out=readonly(p,'13\n2\nE001\n4\nE001\n0\n0\n','Results are unavailable',user=user,password=password)
        assert 'Votes:' not in out and 'Total votes:' not in out and 'V|' not in out

def corrupt(p,data):
    (p/'elections.txt').write_text(data);readonly(p,'0\n','Startup stopped.')

def missing(p):
    (p/'elections.txt').unlink();readonly(p,'0\n','Startup stopped.')

def full_elections(p,overflow=False):
    (p/'elections.txt').write_text(''.join(f'E|E{i}|C001|Election {i}|DRAFT\n' for i in range(101 if overflow else 100)))
    readonly(p,'13\n5\n0\n0\n','Startup stopped.' if overflow else 'The election array is full.')

def full_positions(p,overflow=False):
    (p/'elections.txt').write_text('E|EX|C001|Title|DRAFT\n'+''.join(f'P|P{i}|EX|Position {i}\n' for i in range(301 if overflow else 300)))
    readonly(p,'13\n7\nEX\n0\n0\n','Startup stopped.' if overflow else 'The position array is full.')

def full_candidates(p,overflow=False):
    (p/'students.txt').write_text(''.join(f'S{i:03}|Student {i}\n' for i in range(1,101)))
    total=1001 if overflow else 1000
    data='E|EX|C001|Title|DRAFT\n'+''.join(f'P|P{i}|EX|Position {i}\n' for i in range(11))
    data+=''.join(f'C|C{i}|P{i//100}|S{i%100+1:03}|0\n' for i in range(total))
    (p/'elections.txt').write_text(data)
    readonly(p,'13\n8\nP0\n0\n0\n','Startup stopped.' if overflow else 'The candidate array is full.')

def full_participation(p,overflow=False):
    (p/'students.txt').write_text(''.join(f'S{i:03}|Student {i}\n' for i in range(1,101)))
    data='E|EX|C001|Title|OPEN\n'+''.join(f'P|P{i}|EX|Position {i}\n' for i in range(11))
    data+=''.join(f'C|C{i}|P{i}|S001|{100 if i<10 else (1 if overflow else 0)}\n' for i in range(11))
    data+=''.join(f'V|P{i//100}|S{i%100+1:03}\n' for i in range(1001 if overflow else 1000))
    (p/'elections.txt').write_text(data)
    readonly(p,'13\n3\nEX\nP10\n0\n0\n','Startup stopped.' if overflow else 'The participation array is full.',user='member',password='Member113!')

with tempfile.TemporaryDirectory(prefix='bowie-election-classes-') as tmp:
    classes=Path(tmp)
    build=subprocess.run([str(JDK/'javac'),'-Xlint:all','-d',str(classes)]+[str(f) for f in (ROOT/'src').glob('*.java')],capture_output=True,text=True)
    assert build.returncode==0 and not build.stderr,build.stderr
    check('three steps end to end with persistence and no voter-choice records',lifecycle)
    check('duplicate vote after restart and independent positions',duplicate)
    check('removal and readdition cannot enable a second vote',removal_readdition)
    check('vote save failure undoes both tally and participation',rollback_vote)
    check('setup saves roll back',rollback_setup)
    check('failed closing leaves voting open',rollback_close)
    check('incomplete ballot cannot open',setup_incomplete)
    check('candidate eligibility checked again on opening',departed_candidate)
    check('nonmember cannot inspect or vote',unassigned_member)
    check('live tallies hidden from all roles',open_privacy)
    check('admin cannot vote as a student',lambda p:readonly(p,'13\n3\n0\n0\n','Access denied.'))
    check('mentor cannot vote or manage elections',lambda p:readonly(p,'13\n3\n5\n6\n7\n8\n9\n10\n0\n0\n','Access denied.',user='mentor',password='Mentor113!'))
    check('member cannot manage elections',lambda p:readonly(p,'13\n5\n6\n7\n8\n9\n10\n0\n0\n','Access denied.',user='member',password='Member113!'))
    check('officer cannot manage a different club',lambda p:readonly(p,'13\n5\nEX\nC002\n10\nE002\n0\n0\n','Access denied.',user='officer',password='Officer113!'))
    check('officer can vote as member of another club',lambda p:has(run(p,'13\n3\nE002\nP003\nCA004\nYES\n0\n0\n','officer','Officer113!'),'Vote saved.'))
    check('draft voting refused',lambda p:readonly(p,'13\n3\nE001\n0\n0\n','Voting is not open.',user='member',password='Member113!'))
    check('closed voting refused',lambda p:readonly(p,'13\n3\nE003\n0\n0\n','Voting is not open.',user='member',password='Member113!'))
    check('draft hidden from ordinary members',lambda p:readonly(p,'13\n2\nE001\n0\n0\n','Access denied.',user='member',password='Member113!'))
    check('no results before opening either',lambda p:readonly(p,'13\n4\nE001\n0\n0\n','Results are unavailable'))
    check('closed tie displayed without invented winner',lambda p:readonly(p,'13\n4\nE003\n0\n0\n','Total votes: 2','Tie. No single winner','Tied candidate: Alex Carter','Tied candidate: Jordan Brooks'))
    check('zero votes has no winner',lambda p:has(run(p,'13\n10\nE002\nYES\n4\nE002\n0\n0\n'),'No votes. No winner.'))
    check('cannot close draft or reopen closed election',lambda p:readonly(p,'13\n10\nE001\n9\nE003\n0\n0\n','Only an OPEN election','only be changed in DRAFT'))
    check('ballot changes blocked once open',lambda p:readonly(p,'13\n6\nE002\n7\nE002\n8\nP003\n0\n0\n','only be changed in DRAFT'))
    check('duplicate election IDs case insensitive',lambda p:readonly(p,'13\n5\ne001\n0\n0\n','Invalid or duplicate election ID.'))
    check('duplicate position IDs',lambda p:readonly(p,'13\n7\nE001\np001\n0\n0\n','Invalid or duplicate position ID.'))
    check('duplicate position names within same election',lambda p:readonly(p,'13\n7\nE001\nPX\npresident\n0\n0\n','position name already exists'))
    check('duplicate candidate ID',lambda p:readonly(p,'13\n8\nP001\nca001\n0\n0\n','Invalid or duplicate candidate ID.'))
    check('duplicate nomination',lambda p:readonly(p,'13\n8\nP001\nCX\nS001\n0\n0\n','already a candidate'))
    check('candidate must be club member',lambda p:readonly(p,'13\n8\nP001\nCX\nS003\n0\n0\n','candidate must be a current member'))
    check('blank title',lambda p:readonly(p,'13\n5\nEX\nC001\n\n0\n0\n','Invalid title.'))
    check('delimiter in ID',lambda p:readonly(p,'13\n5\nE|X\n0\n0\n','Invalid or duplicate election ID.'))
    check('close cancellation',lambda p:readonly(p,'13\n10\nE002\nNO\n0\n0\n','Closing cancelled.'))
    check('EOF during creation',lambda p:readonly(p,'13\n5\nEX\nC001\n','Goodbye!'))
    check('vote cancellation',lambda p:readonly(p,'13\n3\nE002\nP003\nCA004\nNO\n0\n0\n','Vote cancelled.',user='officer',password='Officer113!'))
    check('EOF during vote confirmation',lambda p:readonly(p,'13\n3\nE002\nP003\nCA004\n','Vote cancelled.',user='officer',password='Officer113!'))
    check('position must belong to election',lambda p:readonly(p,'13\n3\nE002\nP001\n0\n0\n','Position does not belong',user='officer',password='Officer113!'))
    check('candidate must belong to position',lambda p:readonly(p,'13\n3\nE002\nP003\nCA001\n0\n0\n','Candidate does not belong',user='officer',password='Officer113!'))
    check('missing file',missing)
    base='E|EX|C001|Title|OPEN\nP|PX|EX|President\nC|CX|PX|S001|0\n'
    invalid=[
        'E|EX|C001|Title|UNKNOWN\n', 'E|EX|C999|Title|DRAFT\n',
        'E|EX|C001|Title|DRAFT\nE|ex|C001|Other|DRAFT\n',
        'E|EX|C001|Title|OPEN\n',
        'E|EX|C001|Title|OPEN\nP|PX|EX|President\n',
        'E|EX|C001|Title|DRAFT\nP|PX|UNKNOWN|President\n',
        base.replace('|S001|0','|S999|0'),base.replace('|S001|0','|S001|-1'),
        base.replace('|S001|0','|S001|999999999999'),base.replace('|S001|0','|S001|1'),
        base+'V|PX|S001\n',
        base.replace('|S001|0','|S001|2')+'V|PX|S001\nV|px|s001\n',
        base.replace('|OPEN','|DRAFT').replace('|S001|0','|S001|1')+'V|PX|S001\n',
        base+'V|PX|S999\n',base+'V|UNKNOWN|S001\n',base+'C|CY|PX|S001|0\n',
        'E|EX|C001|Title|DRAFT\nP|PX|EX|President\nP|PY|EX|president\n',
        base+'E|EY|C001|Other|DRAFT\n', 'X|UNKNOWN\n','E|EX|C001||DRAFT\n']
    for i,data in enumerate(invalid):check('invalid file '+str(i),lambda p,d=data:corrupt(p,d))
    check('election array full',full_elections)
    check('election file overflow',lambda p:full_elections(p,True))
    check('position array full',full_positions)
    check('position file overflow',lambda p:full_positions(p,True))
    check('candidate array full',full_candidates)
    check('candidate file overflow',lambda p:full_candidates(p,True))
    check('participation array full',full_participation)
    check('participation file overflow',lambda p:full_participation(p,True))
print(f'\n{passed} election checks passed. Original project data unchanged.')
