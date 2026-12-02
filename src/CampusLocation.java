// Project authors: Ange Maxime and Mbemba
// Stores a campus room and its maximum capacity.
public class CampusLocation {
    private String id;
    private String name;
    private int capacity;

    // Initializes the fields of this new object.
    public CampusLocation(String id, String name, int capacity) {
        this.id = id;
        this.name = name;
        this.capacity = capacity;
    }

    // Getters give other classes access to the private field values.
    public String getId() { return id; }
    public String getName() { return name; }
    public int getCapacity() { return capacity; }
    // Setters change these values after checks in the management class.
    public void setName(String name) { this.name = name; }
    public void setCapacity(int capacity) { this.capacity = capacity; }

    // Prints this object as readable console information.
    public void displayInfo() {
        System.out.println(id + " - " + name + " | Room capacity: " + capacity);
    }
}
