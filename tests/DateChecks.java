import java.time.LocalDate;
import java.time.DateTimeException;
public class DateChecks {
    public static void main(String[] args) {
        int checks = 0;
        for (int y = 1800; y <= 2200; y++) {
            for (int m = 0; m <= 13; m++) {
                for (int d = 0; d <= 32; d++) {
                    String text = String.format("%04d-%02d-%02d", y, m, d);
                    boolean expected;
                    try { LocalDate.of(y,m,d); expected = true; }
                    catch (DateTimeException e) { expected = false; }
                    if (Activity.isValidDate(text) != expected) throw new AssertionError(text);
                    checks++;
                }
            }
        }
        String[] badDates = {null,"","2026-2-01","2026/02/01","2026-02-1a","-001-01-01","2026-02-01 ","2026-０2-01"};
        for (String date:badDates) { if (Activity.isValidDate(date)) throw new AssertionError(date); checks++; }
        for (int h=0;h<24;h++) for(int m=0;m<60;m++) {
            String time=String.format("%02d:%02d",h,m);
            if(Meeting.timeInMinutes(time)!=h*60+m)throw new AssertionError(time);
            checks++;
        }
        String[] badTimes={null,"","24:00","23:60","-1:00","7:00","12:3x","12-30","12:30:00","１２:30"};
        for(String time:badTimes){if(Meeting.timeInMinutes(time)!=-1)throw new AssertionError(time);checks++;}
        Club club=new Club("C","Club"); CampusLocation room=new CampusLocation("R","Room",30);
        Activity a=new Activity("A",club,"Study","2026-12-05",room,20,"14:00","16:00");
        Meeting meeting=new Meeting("M",club,room,"2026-12-05","14:00","16:00",10,"Agenda","","","");
        String[][] slots={{"13:00","14:00"},{"16:00","17:00"},{"15:00","17:00"},{"13:00","15:00"},{"14:00","16:00"},{"16:00","16:00"}};
        boolean[] expected={false,false,true,true,true,false};
        for(int i=0;i<slots.length;i++) {
            if(a.overlaps("2026-12-05",slots[i][0],slots[i][1])!=expected[i])throw new AssertionError("activity "+i);
            if(meeting.overlaps("2026-12-05",slots[i][0],slots[i][1])!=expected[i])throw new AssertionError("meeting "+i);
            checks+=2;
        }
        if(a.overlaps("2026-12-06","15:00","17:00"))throw new AssertionError("different day");checks++;
        if(!Activity.today().equals(LocalDate.now().toString()))throw new AssertionError("today");checks++;
        System.out.println(checks+" date/time and overlap checks passed");
    }
}
