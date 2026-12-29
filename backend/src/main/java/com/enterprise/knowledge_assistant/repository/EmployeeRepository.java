package com.enterprise.knowledge_assistant.repository;

import com.enterprise.knowledge_assistant.domain.Employee;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {

    Optional<Employee> findByEmailIgnoreCase(String email);

    @Query("""
            select e from Employee e
            where lower(e.fullName)   like lower(concat('%', :q, '%'))
               or lower(e.email)      like lower(concat('%', :q, '%'))
               or lower(e.jobTitle)   like lower(concat('%', :q, '%'))
               or lower(e.department) like lower(concat('%', :q, '%'))
            order by e.fullName
            """)
    List<Employee> search(@Param("q") String q, Pageable pageable);
}