// Project authors: Ange Maxime and Mbemba
import java.io.File;
import java.io.IOException;
import java.io.BufferedReader;
import java.io.FileReader;
import java.io.BufferedWriter;
import java.io.FileWriter;

// Loads and saves elections, candidates, totals, and participation in one TXT file.
public class ElectionFile {
    // One snapshot stores the tally and participation markers together.
    // Counts are returned in this order: elections, positions, candidates, participations.
    public int[] load(Election[] elections, ElectionPosition[] positions, ElectionCandidate[] candidates,
                      ElectionParticipation[] participation, ClubManagement clubs, StudentManagement students) {
        int ec = 0, pc = 0, cc = 0, vc = 0;
        int previousGroup = 0;
        try (BufferedReader reader = new BufferedReader(new FileReader(new File("elections.txt")))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] f = line.split("\\|", -1);
                for (int i = 0; i < f.length; i++) {
                    f[i] = f[i].trim();
                    if (f[i].isEmpty()) { throw new IOException("Empty election field."); }
                }
                int group;
                switch (f[0]) {
                    case "E": group = 1; break;
                    case "P": group = 2; break;
                    case "C": group = 3; break;
                    case "V": group = 4; break;
                    default: throw new IOException("Unknown election record type.");
                }
                if (group < previousGroup) { throw new IOException("Records must follow E, P, C, V order."); }
                previousGroup = group;
                switch (f[0]) {
                    case "E":
                        if (f.length != 5 || ec == elections.length) { throw new IOException("Invalid election record or full array."); }
                        Club club = clubs.searchClub(f[2]);
                        if (club == null || !Election.validStatus(f[4])) { throw new IOException("Invalid election club or status."); }
                        for (int i = 0; i < ec; i++) {
                            if (elections[i].getId().equalsIgnoreCase(f[1])) { throw new IOException("Duplicate election ID."); }
                        }
                        elections[ec++] = new Election(f[1], club, f[3], f[4]);
                        break;
                    case "P":
                        if (f.length != 4 || pc == positions.length) { throw new IOException("Invalid position record or full array."); }
                        Election election = findElection(elections, ec, f[2]);
                        if (election == null) { throw new IOException("Unknown election for position."); }
                        for (int i = 0; i < pc; i++) {
                            if (positions[i].getId().equalsIgnoreCase(f[1])
                                    || (positions[i].getElection() == election && positions[i].getName().equalsIgnoreCase(f[3]))) {
                                throw new IOException("Duplicate position ID or name in election.");
                            }
                        }
                        positions[pc++] = new ElectionPosition(f[1], election, f[3]);
                        break;
                    case "C":
                        if (f.length != 5 || cc == candidates.length) { throw new IOException("Invalid candidate record or full array."); }
                        ElectionPosition position = findPosition(positions, pc, f[2]);
                        Student student = students.searchStudent(f[3]);
                        int votes = Integer.parseInt(f[4]);
                        if (position == null || student == null || votes < 0 || votes > participation.length) {
                            throw new IOException("Invalid candidate reference or tally.");
                        }
                        for (int i = 0; i < cc; i++) {
                            if (candidates[i].getId().equalsIgnoreCase(f[1])
                                    || (candidates[i].getPosition() == position && candidates[i].getStudent() == student)) {
                                throw new IOException("Duplicate candidate ID or nomination.");
                            }
                        }
                        candidates[cc++] = new ElectionCandidate(f[1], position, student, votes);
                        break;
                    case "V":
                        if (f.length != 3 || vc == participation.length) { throw new IOException("Invalid participation record or full array."); }
                        ElectionPosition votedPosition = findPosition(positions, pc, f[1]);
                        Student voter = students.searchStudent(f[2]);
                        if (votedPosition == null || voter == null || votedPosition.getElection().getStatus().equals("DRAFT")) {
                            throw new IOException("Invalid participation reference or election status.");
                        }
                        for (int i = 0; i < vc; i++) {
                            if (participation[i].getPosition() == votedPosition && participation[i].getStudent() == voter) {
                                throw new IOException("Duplicate vote participation.");
                            }
                        }
                        // Current membership is not required to reload historical records.
                        participation[vc++] = new ElectionParticipation(votedPosition, voter);
                        break;
                }
            }
            for (int i = 0; i < pc; i++) {
                int nominations = 0, totalVotes = 0, totalParticipation = 0;
                for (int j = 0; j < cc; j++) {
                    if (candidates[j].getPosition() == positions[i]) { nominations++; totalVotes += candidates[j].getVotes(); }
                }
                for (int j = 0; j < vc; j++) {
                    if (participation[j].getPosition() == positions[i]) { totalParticipation++; }
                }
                if (totalVotes != totalParticipation
                        || (positions[i].getElection().getStatus().equals("DRAFT") && totalVotes != 0)
                        || (!positions[i].getElection().getStatus().equals("DRAFT") && nominations == 0)) {
                    throw new IOException("Inconsistent candidate totals, participation or ballot.");
                }
            }
            for (int i = 0; i < ec; i++) {
                int numberOfPositions = 0;
                for (int j = 0; j < pc; j++) { if (positions[j].getElection() == elections[i]) { numberOfPositions++; } }
                if (!elections[i].getStatus().equals("DRAFT") && numberOfPositions == 0) {
                    throw new IOException("An open or closed election must contain positions.");
                }
            }
            return new int[] {ec, pc, cc, vc};
        } catch (IOException | NumberFormatException exception) {
            System.out.println("Could not load elections.txt: " + exception.getMessage());
            return null;
        }
    }

    // Resolves a stored ID to an object already loaded in memory.
    private Election findElection(Election[] elections, int count, String id) {
        for (int i = 0; i < count; i++) { if (elections[i].getId().equalsIgnoreCase(id)) { return elections[i]; } }
        return null;
    }

    // Resolves a stored ID to an object already loaded in memory.
    private ElectionPosition findPosition(ElectionPosition[] positions, int count, String id) {
        for (int i = 0; i < count; i++) { if (positions[i].getId().equalsIgnoreCase(id)) { return positions[i]; } }
        return null;
    }

    // Rewrites the TXT file with the used array entries, using the class File I/O pattern.
    public boolean save(Election[] elections, int ec, ElectionPosition[] positions, int pc,
                        ElectionCandidate[] candidates, int cc, ElectionParticipation[] participation, int vc) {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter("elections.txt"))) {
            for (int i = 0; i < ec; i++) {
                Election e = elections[i];
                writer.write("E|" + e.getId() + "|" + e.getClub().getId() + "|" + e.getTitle() + "|" + e.getStatus());
                writer.newLine();
            }
            for (int i = 0; i < pc; i++) {
                ElectionPosition p = positions[i];
                writer.write("P|" + p.getId() + "|" + p.getElection().getId() + "|" + p.getName());
                writer.newLine();
            }
            for (int i = 0; i < cc; i++) {
                ElectionCandidate c = candidates[i];
                writer.write("C|" + c.getId() + "|" + c.getPosition().getId() + "|" + c.getStudent().getId() + "|" + c.getVotes());
                writer.newLine();
            }
            for (int i = 0; i < vc; i++) {
                ElectionParticipation v = participation[i];
                writer.write("V|" + v.getPosition().getId() + "|" + v.getStudent().getId());
                writer.newLine();
            }
            return true;
        } catch (IOException exception) {
            System.out.println("Could not save elections.txt: " + exception.getMessage());
            return false;
        }
    }
}
