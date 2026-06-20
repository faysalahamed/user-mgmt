package com.usermgmt.service;

import com.usermgmt.dto.UserDto;
import com.usermgmt.model.User;
import com.usermgmt.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.*;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class UserService {

    private final UserRepository userRepository;

    @Value("${app.upload.dir:/uploads}")
    private String uploadDir;

    @Value("${app.base-url:http://localhost:8080}")
    private String baseUrl;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public List<UserDto> getAllUsers() {
        return userRepository.findAll().stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    public UserDto getUserById(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + id));
        return toDto(user);
    }

    public UserDto createUser(String name, String email, String phone,
                              String address, MultipartFile image) throws IOException {
        if (userRepository.existsByEmail(email)) {
            throw new RuntimeException("Email already in use: " + email);
        }

        User user = new User();
        user.setName(name);
        user.setEmail(email);
        user.setPhone(phone);
        user.setAddress(address);

        if (image != null && !image.isEmpty()) {
            String imagePath = saveImage(image);
            user.setImagePath(imagePath);
        }

        return toDto(userRepository.save(user));
    }

    public UserDto updateUser(Long id, String name, String email, String phone,
                              String address, MultipartFile image) throws IOException {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + id));

        user.setName(name);
        user.setEmail(email);
        user.setPhone(phone);
        user.setAddress(address);

        if (image != null && !image.isEmpty()) {
            // Delete old image
            if (user.getImagePath() != null) {
                deleteImage(user.getImagePath());
            }
            String imagePath = saveImage(image);
            user.setImagePath(imagePath);
        }

        return toDto(userRepository.save(user));
    }

    public void deleteUser(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + id));
        if (user.getImagePath() != null) {
            deleteImage(user.getImagePath());
        }
        userRepository.delete(user);
    }

    private String saveImage(MultipartFile file) throws IOException {
        Path uploadPath = Paths.get(uploadDir);
        if (!Files.exists(uploadPath)) {
            Files.createDirectories(uploadPath);
        }
        String filename = UUID.randomUUID() + "_" + file.getOriginalFilename();
        Path filePath = uploadPath.resolve(filename);
        Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);
        return filename;
    }

    private void deleteImage(String filename) {
        try {
            Path filePath = Paths.get(uploadDir, filename);
            Files.deleteIfExists(filePath);
        } catch (IOException e) {
            // log and continue
        }
    }

    private UserDto toDto(User user) {
        String imageUrl = user.getImagePath() != null
                ? baseUrl + "/api/users/images/" + user.getImagePath()
                : null;
        return new UserDto(
                user.getId(), user.getName(), user.getEmail(),
                user.getPhone(), user.getAddress(), imageUrl,
                user.getCreatedAt(), user.getUpdatedAt()
        );
    }
}
