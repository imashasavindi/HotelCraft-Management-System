package com.hotelcraft.config;

import com.hotelcraft.model.*;
import com.hotelcraft.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.util.Set;
import java.util.HashSet;

@Component
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final PasswordEncoder passwordEncoder;
    private final ProductRepository productRepository;
    private final RawMaterialRepository rawMaterialRepository;
    private final MaterialCategoryRepository categoryRepository;
    private final BookingRepository bookingRepository;
    private final BookingItemRepository bookingItemRepository;
    private final PaymentRepository paymentRepository;

    public DataInitializer(UserRepository userRepository,
            RoleRepository roleRepository,
            PermissionRepository permissionRepository,
            PasswordEncoder passwordEncoder,
            ProductRepository productRepository,
            RawMaterialRepository rawMaterialRepository,
            MaterialCategoryRepository categoryRepository,
            BookingRepository bookingRepository,
            BookingItemRepository bookingItemRepository,
            PaymentRepository paymentRepository) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.permissionRepository = permissionRepository;
        this.passwordEncoder = passwordEncoder;
        this.productRepository = productRepository;
        this.rawMaterialRepository = rawMaterialRepository;
        this.categoryRepository = categoryRepository;
        this.bookingRepository = bookingRepository;
        this.bookingItemRepository = bookingItemRepository;
        this.paymentRepository = paymentRepository;
    }

    @Override
    @Transactional
    public void run(String... args) throws Exception {
        // Data wipe disabled for persistence
        // --- Seed Permissions ---
        Permission userRead = perm("USER_READ");
        Permission userCreate = perm("USER_CREATE");
        Permission userUpdate = perm("USER_UPDATE");
        Permission userDelete = perm("USER_DELETE");
        Permission roleRead = perm("ROLE_READ");
        Permission roleCreate = perm("ROLE_CREATE");
        Permission roleUpdate = perm("ROLE_UPDATE");
        Permission roleDelete = perm("ROLE_DELETE");

        // --- Inventory Permissions ---
        Permission invRead = perm("INVENTORY_READ");
        Permission invCreate = perm("INVENTORY_CREATE");
        Permission invUpdate = perm("INVENTORY_UPDATE");
        Permission invDelete = perm("INVENTORY_DELETE");

        // --- Booking Permissions ---
        Permission bookingRead = perm("BOOKING_READ_ALL");
        Permission bookingManage = perm("BOOKING_MANAGE");

        // --- Cart Permissions ---
        Permission cartDiscount = perm("CART_DISCOUNT");
        Permission cartEdit = perm("CART_EDIT");

        Role adminRole = seedRole("ROLE_ADMIN",
                Set.of(userRead, userCreate, userUpdate, userDelete,
                        roleRead, roleCreate, roleUpdate, roleDelete,
                        invRead, invCreate, invUpdate, invDelete,
                        bookingRead, bookingManage,
                        cartDiscount, cartEdit));

        // --- Seed Admin User ---
        if (!userRepository.existsByEmail("admin@hotelcraft.com")) {
            User admin = new User();
            admin.setFullName("System Admin");
            admin.setEmail("admin@hotelcraft.com");
            admin.setPassword(passwordEncoder.encode(java.util.Objects.requireNonNull(System.getenv("HOTELCRAFT_ADMIN_PASSWORD"), "Set HOTELCRAFT_ADMIN_PASSWORD before creating the demo admin")));
            admin.setPhone("1234567890");
            admin.setAddress("System HQ");
            admin.setRoles(Set.of(adminRole));
            userRepository.save(admin);
        }

        // --- Cleanup Dummy Values ---
        Set<String> dummyRoles = Set.of(
                "ROLE_BOOKING_MANAGER", "ROLE_CART_EDIT", "ROLE_INVENTORY_MANAGER",
                "ROLE_STORE_ADMIN", "ROLE_STORE_CREATE", "ROLE_USER",
                "ROLE_PROJECT_MANAGER", "ROLE_FINANCE_MANAGER", "ROLE_USER_MANAGER");

        roleRepository.findAll().forEach(role -> {
            if (dummyRoles.contains(role.getName())) {
                // Remove role from all users first to avoid constraint violations
                userRepository.findAll().forEach(user -> {
                    if (user.getRoles().contains(role)) {
                        user.getRoles().remove(role);
                        userRepository.save(user);
                    }
                });
                roleRepository.delete(role);
            }
        });
    }

    private Permission perm(String name) {
        return permissionRepository.findByName(name)
                .orElseGet(() -> permissionRepository.save(new Permission(name)));
    }

    private Role seedRole(String name, Set<Permission> permissions) {
        Role role = roleRepository.findByName(name).orElse(new Role(name));
        role.setPermissions(new HashSet<>(permissions));
        return roleRepository.save(role);
    }
}
