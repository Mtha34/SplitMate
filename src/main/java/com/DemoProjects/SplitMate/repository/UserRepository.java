package com.DemoProjects.SplitMate.repository;

import com.DemoProjects.SplitMate.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {
}
