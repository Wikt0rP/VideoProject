package org.example.videoapi21.util;

import org.example.videoapi21.Entity.AppUser;
import org.example.videoapi21.Entity.Role;
import org.example.videoapi21.Enum.ERole;
import org.example.videoapi21.Repository.AppUserRepository;
import org.example.videoapi21.Repository.RoleRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration
@Profile({"test"})
public class DatabaseInitializer {

    @Bean
    CommandLineRunner initDefaultData(AppUserRepository userRepository, RoleRepository roleRepository) {
        return args -> {
            if (userRepository.count() == 0) {

                Role userRole = new Role(ERole.ROLE_USER);
                roleRepository.save(userRole);


                AppUser defaultUser = new AppUser("SystemUser", "defaultPassword", userRole);
                userRepository.save(defaultUser);

            }
        };
    }
}
