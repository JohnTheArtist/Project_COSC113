// Project authors: Ange Maxime and Mbemba
import java.io.File;
import java.io.IOException;
import java.io.BufferedReader;
import java.io.FileReader;
import java.io.BufferedWriter;
import java.io.FileWriter;

// Loads and saves campus locations in a TXT file.
public class CampusLocationFile {
    // Reads and validates TXT records before storing objects in the array.
    public int load(CampusLocation[] locations) {
        int count = 0;
        try (BufferedReader reader = new BufferedReader(new FileReader(new File("locations.txt")))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] fields = line.split("\\|", -1);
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
            return count;
        } catch (IOException | NumberFormatException exception) {
            System.out.println("Could not load locations.txt: " + exception.getMessage());
            return -1;
        }
    }

    // Rewrites the TXT file with the used array entries, using the class File I/O pattern.
    public boolean save(CampusLocation[] locations, int count) {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter("locations.txt"))) {
            for (int i = 0; i < count; i++) {
                writer.write(locations[i].getId() + "|" + locations[i].getName() + "|" + locations[i].getCapacity());
                writer.newLine();
            }
            return true;
        } catch (IOException exception) {
            System.out.println("Could not save locations.txt: " + exception.getMessage());
            return false;
        }
    }
}
