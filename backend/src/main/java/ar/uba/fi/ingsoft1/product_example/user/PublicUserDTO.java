package ar.uba.fi.ingsoft1.product_example.user;

record PublicUserDTO(String username, String displayName) {
    PublicUserDTO(User user) {
        this(user.getUsername(), user.getDisplayName());
    }
}
