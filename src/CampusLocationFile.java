// Project authors: Ange Maxime and Mbemba
import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Scanner;

// Loads and saves campus locations in a TXT file.
public class CampusLocationFile {
    // Reads and validates TXT records before storing objects in the array.
    public int load(CampusLocation[] locations) {
        int count = 0;
        try (Scanner reader = new Scanner(new File("locations.txt"), "UTF-8")) {
            while (reader.hasNextLine()) {
                String[] fields = reader.nextLine().split("\\|", -1);
                if (fields.length != 3 || count == locations.length) {
                    throw new IOException("Invalid location record or array capacity exceeded.");
                }
                for (int i = 0; i < fields.length; i++) { fields[i] = fields[i].trim(); }
                int capacity = Integer.parseInt(fields[2]);
                if (fields[0].isEmpty() || fields[1].isEmpty() || capacity <= 0) {
                    throw new IOException("Invalid location ID, name or capacity.");
                }
                for (int i = 0; i < count; i++) {
                    if (locations[i].getId().equalsIgnoreCase(fields[0])) { throw new IOException("Duplicate location ID."); }
                }
                locations[count++] = new CampusLocation(fields[0], fields[1], capacity);
            }
            if (reader.ioException() != null) { throw reader.ioException(); }
            return count;
        } catch (IOException | NumberFormatException exception) {
            System.out.println("Could not load locations.txt: " + exception.getMessage());
            return -1;
        }
    }

    // Writes used array entries to a temporary file before replacing the saved file.
    public boolean save(CampusLocation[] locations, int count) {
        File temporary = new File("locations.txt.tmp");
        try {
            try (PrintWriter writer = new PrintWriter(temporary, "UTF-8")) {
                for (int i = 0; i < count; i++) {
                    writer.println(locations[i].getId() + "|" + locations[i].getName() + "|" + locations[i].getCapacity());
                }
                if (writer.checkError()) { throw new IOException("Writing locations failed."); }
            }
            Files.move(temporary.toPath(), new File("locations.txt").toPath(), StandardCopyOption.REPLACE_EXISTING);
            return true;
        } catch (IOException exception) {
            System.out.println("Could not save locations.txt: " + exception.getMessage());
            return false;
        }
    }
}
