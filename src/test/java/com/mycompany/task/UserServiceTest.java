package com.mycompany.task;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.security.NoSuchProviderException;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("UserService Unit Tests")
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private AddressService addressService;

    @InjectMocks
    private UserService userService;

    private User testUser;
    private Address testAddress;

    
    @BeforeEach
    void setUp() {
        testAddress = new Address();
        testAddress.setAddressId(1);
        testAddress.setUserId(1);
        testAddress.setCountry("Ukraine");
        testAddress.setCity("Lviv");
        testAddress.setStreet("Main St");
        testAddress.setBuilding("10");

        testUser = new User();
        testUser.setUserId(1);
        testUser.setName("Alex");
        testUser.setEmail("alex@example.com");
        testUser.setPhoneNumber("+38050134522");
        testUser.setAge(20);
        testUser.setAddress(testAddress);
    }

    // ==================== getUser() Tests ====================

    @Test
    @DisplayName("getUser: should return user with address when user exists")
    void getUser_ShouldReturnUserWithAddress_WhenUserExists() throws NoSuchProviderException {
        // Arrange
        when(userRepository.findUser(1)).thenReturn(testUser);
        when(addressService.findAddress(1)).thenReturn(testAddress);

        // Act
        User result = userService.getUser(1);

        // Assert
        assertThat(result).isNotNull();
        assertThat(result.getUserId()).isEqualTo(1);
        assertThat(result.getAddress()).isEqualTo(testAddress);
        verify(userRepository, times(1)).findUser(1);
        verify(addressService, times(1)).findAddress(1);
    }

    @Test
    @DisplayName("getUser: should throw IllegalArgumentException when id is null")
    void getUser_ShouldThrowException_WhenIdIsNull() throws NoSuchProviderException{
        // Act & Assert
        assertThatThrownBy(() -> userService.getUser(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("userId could not be null");
        
        verify(userRepository, never()).findUser(any());
        verify(addressService, never()).findAddress(any());
    }

    @Test
    @DisplayName("getUser: should throw IllegalArgumentException when user not found")
    void getUser_ShouldThrowException_WhenUserNotFound() throws NoSuchProviderException {
        // Arrange
        when(userRepository.findUser(999)).thenReturn(null);

        // Act & Assert
        assertThatThrownBy(() -> userService.getUser(999))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Could not find user with id=999");
        
        verify(userRepository, times(1)).findUser(999);
        verify(addressService, never()).findAddress(any());
    }

    @Test
    @DisplayName("getUser: should propagate NoSuchProviderException from repository")
    void getUser_ShouldPropagateException_WhenRepositoryThrows() throws NoSuchProviderException {
        // Arrange
        when(userRepository.findUser(1)).thenThrow(new NoSuchProviderException("DB error"));

        // Act & Assert
        assertThatThrownBy(() -> userService.getUser(1))
                .isInstanceOf(NoSuchProviderException.class)
                .hasMessage("DB error");
    }

    // ==================== deleteUser() Tests ====================

    @Test
    @DisplayName("deleteUser: should delete user and address successfully")
    void deleteUser_ShouldDeleteUserAndAddress_WhenUserExists() throws NoSuchProviderException {
        // Arrange
        when(userRepository.findUser(1)).thenReturn(testUser);
        when(addressService.findAddress(1)).thenReturn(testAddress);
        // No need to mock void methods - they do nothing by default

        // Act
        userService.deleteUser(1);

        // Assert
        verify(userRepository, times(1)).findUser(1);
        verify(addressService, times(1)).findAddress(1);
        verify(addressService, times(1)).deleteAddress(1);
        verify(userRepository, times(1)).deleteUser(1);
    }

    @Test
    @DisplayName("deleteUser: should throw IllegalArgumentException when id is null")
    void deleteUser_ShouldThrowException_WhenIdIsNull() throws NoSuchProviderException {
        // Act & Assert
        assertThatThrownBy(() -> userService.deleteUser(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("userId could not be null");
        
        verify(userRepository, never()).findUser(any());
        verify(addressService, never()).deleteAddress(any());
    }

    @Test
    @DisplayName("deleteUser: should propagate exception from address service")
    void deleteUser_ShouldPropagateException_WhenAddressServiceThrows() throws NoSuchProviderException {
        // Arrange
        when(userRepository.findUser(1)).thenReturn(testUser);
        when(addressService.findAddress(1)).thenReturn(testAddress);
        doAnswer(invocation -> {
            throw new NoSuchProviderException("Delete failed");
        }).when(addressService).deleteAddress(1);

        // Act & Assert
        assertThatThrownBy(() -> userService.deleteUser(1))
                .isInstanceOf(NoSuchProviderException.class)
                .hasMessage("Delete failed");
        
        verify(userRepository, never()).deleteUser(any());
    }

    // ==================== createUser() Tests ====================

    @Test
    @DisplayName("createUser: should create user successfully with valid data")
    void createUser_ShouldCreateUser_WhenAllDataIsValid() throws NoSuchProviderException {
        // Arrange
        when(addressService.addAddress(testAddress)).thenReturn(testAddress);
        when(userRepository.saveUser(any(User.class))).thenReturn(testUser);

        // Act
        User result = userService.createUser(testUser);

        // Assert
        assertThat(result).isNotNull();
        assertThat(result.getName()).isEqualTo("Alex"); // 'a' replaced with 'A'
        verify(addressService, times(1)).addAddress(testAddress);
        verify(userRepository, times(1)).saveUser(any(User.class));
    }

    @Test
    @DisplayName("createUser: should replace 'a' with 'A' in name")
    void createUser_ShouldReplaceAWithUppercaseA_InName() throws NoSuchProviderException {
        // Arrange
        testUser.setName("alan");
        when(addressService.addAddress(testAddress)).thenReturn(testAddress);
        when(userRepository.saveUser(any(User.class))).thenReturn(testUser);

        // Act
        User result = userService.createUser(testUser);

        // Assert
        assertThat(result.getName()).isEqualTo("AlAn");
        verify(userRepository, times(1)).saveUser(any(User.class));
    }

    @Test
    @DisplayName("createUser: should throw exception when userId is null")
    void createUser_ShouldThrowException_WhenUserIdIsNull() {
        // Arrange
        testUser.setUserId(null);

        // Act & Assert
        assertThatThrownBy(() -> userService.createUser(testUser))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("userId could not be null");
    }

    @Test
    @DisplayName("createUser: should throw exception when address is null")
    void createUser_ShouldThrowException_WhenAddressIsNull() {
        // Arrange
        testUser.setAddress(null);

        // Act & Assert
        assertThatThrownBy(() -> userService.createUser(testUser))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Address could not be null");
    }

    @Test
    @DisplayName("createUser: should throw exception when addressId is null")
    void createUser_ShouldThrowException_WhenAddressIdIsNull() {
        // Arrange
        testAddress.setAddressId(null);

        // Act & Assert
        assertThatThrownBy(() -> userService.createUser(testUser))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("addressId could not be null");
    }

    @Test
    @DisplayName("createUser: should throw exception when user is null")
    void createUser_ShouldThrowException_WhenUserIsNull() {
        // Act & Assert
        assertThatThrownBy(() -> userService.createUser(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("user could not be null");
    }

    // ==================== Age Validation Tests ====================

    @Test
    @DisplayName("createUser: should throw exception when age is null")
    void createUser_ShouldThrowException_WhenAgeIsNull() {
        // Arrange
        testUser.setAge(null);

        // Act & Assert
        assertThatThrownBy(() -> userService.createUser(testUser))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("age could not be null");
    }

    @Test
    @DisplayName("createUser: should throw exception when age is negative")
    void createUser_ShouldThrowException_WhenAgeIsNegative() {
        // Arrange
        testUser.setAge(-1);

        // Act & Assert
        assertThatThrownBy(() -> userService.createUser(testUser))
                .isInstanceOf(ArithmeticException.class)
                .hasMessage("wrong age");
    }

    @Test
    @DisplayName("createUser: should throw exception when age is greater than 20")
    void createUser_ShouldThrowException_WhenAgeIsGreaterThan20() {
        // Arrange
        testUser.setAge(21);

        // Act & Assert
        assertThatThrownBy(() -> userService.createUser(testUser))
                .isInstanceOf(ArithmeticException.class)
                .hasMessage("wrong age");
    }

    @Test
    @DisplayName("createUser: should accept age 0 (boundary)")
    void createUser_ShouldAcceptAge0() throws NoSuchProviderException {
        // Arrange
        testUser.setAge(0);
        when(addressService.addAddress(testAddress)).thenReturn(testAddress);
        when(userRepository.saveUser(any(User.class))).thenReturn(testUser);

        // Act
        User result = userService.createUser(testUser);

        // Assert
        assertThat(result).isNotNull();
        assertThat(result.getAge()).isEqualTo(0);
    }

    @Test
    @DisplayName("createUser: should accept age 20 (boundary)")
    void createUser_ShouldAcceptAge20() throws NoSuchProviderException {
        // Arrange
        testUser.setAge(20);
        when(addressService.addAddress(testAddress)).thenReturn(testAddress);
        when(userRepository.saveUser(any(User.class))).thenReturn(testUser);

        // Act
        User result = userService.createUser(testUser);

        // Assert
        assertThat(result).isNotNull();
        assertThat(result.getAge()).isEqualTo(20);
    }

    // ==================== Email Validation Tests ====================

    @Test
    @DisplayName("createUser: should throw exception when email is null")
    void createUser_ShouldThrowException_WhenEmailIsNull() {
        // Arrange
        testUser.setEmail(null);

        // Act & Assert
        assertThatThrownBy(() -> userService.createUser(testUser))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("email could not be null");
    }

    @Test
    @DisplayName("createUser: should throw exception when email is empty")
    void createUser_ShouldThrowException_WhenEmailIsEmpty() {
        // Arrange
        testUser.setEmail("");

        // Act & Assert
        assertThatThrownBy(() -> userService.createUser(testUser))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("email could not be null");
    }

    @Test
    @DisplayName("createUser: should throw exception when email missing @")
    void createUser_ShouldThrowException_WhenEmailMissingAtSymbol() {
        // Arrange
        testUser.setEmail("invalidemail.com");

        // Act & Assert
        assertThatThrownBy(() -> userService.createUser(testUser))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("wrong email");
    }

    // ==================== Phone Validation Tests ====================

    @Test
    @DisplayName("createUser: should throw exception when phone is null")
    void createUser_ShouldThrowException_WhenPhoneIsNull() {
        // Arrange
        testUser.setPhoneNumber(null);

        // Act & Assert
        assertThatThrownBy(() -> userService.createUser(testUser))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("phoneNumber could not be null");
    }

    @Test
    @DisplayName("createUser: should throw exception when phone is empty")
    void createUser_ShouldThrowException_WhenPhoneIsEmpty() {
        // Arrange
        testUser.setPhoneNumber("");

        // Act & Assert
        assertThatThrownBy(() -> userService.createUser(testUser))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("phoneNumber could not be null");
    }

    @Test
    @DisplayName("createUser: should throw exception when phone doesn't start with +")
    void createUser_ShouldThrowException_WhenPhoneDoesNotStartWithPlus() {
        // Arrange
        testUser.setPhoneNumber("380501234567");

        // Act & Assert
        assertThatThrownBy(() -> userService.createUser(testUser))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("phoneNumber should start with '+'");
    }

    @Test
    @DisplayName("createUser: should throw exception when phone length is not 12")
    void createUser_ShouldThrowException_WhenPhoneLengthIsNot12() {
        // Arrange
        testUser.setPhoneNumber("+38050123");

        // Act & Assert
        assertThatThrownBy(() -> userService.createUser(testUser))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("wrong phone number");
    }

    @Test
    @DisplayName("createUser: should throw exception when phone contains 67")
    void createUser_ShouldThrowException_WhenPhoneContains67() {
        // Arrange
        testUser.setPhoneNumber("+380671234567");

        // Act & Assert
        assertThatThrownBy(() -> userService.createUser(testUser))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("wrong phone number");
    }

    // ==================== Name Validation Tests ====================

    @Test
    @DisplayName("createUser: should throw exception when name is null")
    void createUser_ShouldThrowException_WhenNameIsNull() {
        // Arrange
        testUser.setName(null);

        // Act & Assert
        assertThatThrownBy(() -> userService.createUser(testUser))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("name could not be null");
    }

    @Test
    @DisplayName("createUser: should throw exception when name is empty")
    void createUser_ShouldThrowException_WhenNameIsEmpty() {
        // Arrange
        testUser.setName("");

        // Act & Assert
        assertThatThrownBy(() -> userService.createUser(testUser))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("name could not be null");
    }

    @Test
    @DisplayName("createUser: should throw exception when name doesn't start with A")
    void createUser_ShouldThrowException_WhenNameDoesNotStartWithA() {
        // Arrange
        testUser.setName("Bob");

        // Act & Assert
        assertThatThrownBy(() -> userService.createUser(testUser))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("name should start with 'A'");
    }

    @Test
    @DisplayName("createUser: should throw exception when name length > 20")
    void createUser_ShouldThrowException_WhenNameLengthGreaterThan20() {
        // Arrange
        testUser.setName("Alexanderrrrrrrrrrrrr");

        // Act & Assert
        assertThatThrownBy(() -> userService.createUser(testUser))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("wrong name");
    }

    @Test
    @DisplayName("createUser: should accept name with exactly 20 characters")
    void createUser_ShouldAcceptNameWith20Characters() throws NoSuchProviderException {
        // Arrange
        testUser.setName("Alexanderrrrrrrrrrrr");
        when(addressService.addAddress(testAddress)).thenReturn(testAddress);
        when(userRepository.saveUser(any(User.class))).thenReturn(testUser);

        // Act
        User result = userService.createUser(testUser);

        // Assert
        assertThat(result).isNotNull();
        assertThat(result.getName()).hasSize(20);
    }
}
