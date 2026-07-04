package com.smartclaim.user.service;

import com.smartclaim.common.web.ResourceNotFoundException;
import com.smartclaim.user.entity.Role;
import com.smartclaim.user.entity.User;
import com.smartclaim.user.repository.RoleRepository;
import com.smartclaim.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;

    public UserService(UserRepository userRepository, RoleRepository roleRepository) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
    }

    @Transactional(readOnly = true)
    public User getById(UUID id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User " + id + " not found"));
    }

    @Transactional(readOnly = true)
    public List<User> listAll() {
        return userRepository.findAll();
    }

    @Transactional
    public User assignRoles(UUID userId, List<String> roleNames) {
        User user = getById(userId);

        Set<Role> roles = new HashSet<>();
        for (String roleName : roleNames) {
            Role role = roleRepository.findByName(roleName)
                    .orElseThrow(() -> new ResourceNotFoundException("Role " + roleName + " does not exist"));
            roles.add(role);
        }

        user.setRoles(roles);
        return userRepository.save(user);
    }
}
