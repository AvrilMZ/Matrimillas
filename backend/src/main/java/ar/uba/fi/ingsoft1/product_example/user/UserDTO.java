package ar.uba.fi.ingsoft1.product_example.user;

record UserDTO(String username, String displayName, String email) {
    UserDTO(User user) {
        this(user.getUsername(), user.getDisplayName(), user.getEmail());
    }
}
