package studentmanagement.dao;

import studentmanagement.model.Student;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface StudentDAO {
    int insert(String name, String email, String department) throws SQLException;
    Optional<Student> findById(int id) throws SQLException;
    List<Student> findAll() throws SQLException;
    boolean update(int id, String name, String email, String department) throws SQLException;
    boolean delete(int id) throws SQLException;
}
