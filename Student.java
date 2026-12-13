package studentmanagement.model;

public class Student {
    private final int id;
    private final String name;
    private final String email;
    private final String department;
    private final String createdAt;

    public Student(int id, String name, String email, String department, String createdAt) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.department = department;
        this.createdAt = createdAt;
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getDepartment() { return department; }
    public String getCreatedAt() { return createdAt; }
}
