// Project authors: Ange Maxime and Mbemba
// Stores the ID and name of one faculty member.
public class Faculty {
    // Information stored in each faculty object
    private String id;
    private String name;

    // Initializes the fields of this new object.
    public Faculty(String id, String name) {
        this.id = id;
        this.name = name;
    }

    // Getters give other classes access to the private field values.
    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    // Setters change these values after checks in the management class.
    public void setName(String name) {
        this.name = name;
    }

    // Prints this object as readable console information.
    public void displayInfo() {
        System.out.println(id + " - " + name);
    }
}
