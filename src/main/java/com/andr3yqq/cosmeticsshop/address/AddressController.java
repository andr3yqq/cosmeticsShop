package com.andr3yqq.cosmeticsshop.address;

import com.andr3yqq.cosmeticsshop.exception.NotFoundException;
import com.andr3yqq.cosmeticsshop.exception.ForbiddenException;
import com.andr3yqq.cosmeticsshop.user.CurrentUserService;
import com.andr3yqq.cosmeticsshop.user.User;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/addresses")
@RequiredArgsConstructor
public class AddressController {

    private final AddressService addressService;
    private final CurrentUserService currentUserService;
    private final AddressMapper addressMapper;

    @GetMapping("/me")
    public ResponseEntity<AddressResponse> getMyAddress() {
        User user = currentUserService.get();
        if (user.getAddress() == null) {
            throw new NotFoundException("Address not found.");
        }
        return ResponseEntity.ok(addressMapper.toAddressResponse(user.getAddress()));
    }

    @PostMapping
    public ResponseEntity<AddressResponse> createMyAddress(@Valid @RequestBody AddressRequest request) {
        User user = currentUserService.get();
        Address savedAddress = addressService.createAddressForUser(user.getId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(addressMapper.toAddressResponse(savedAddress));
    }

    @PutMapping
    public ResponseEntity<AddressResponse> updateMyAddress(@Valid @RequestBody AddressRequest request) {
        User user = currentUserService.get();
        Address updatedAddress = addressService.updateAddressForUser(user.getId(), request);
        return ResponseEntity.ok(addressMapper.toAddressResponse(updatedAddress));
    }

    @DeleteMapping
    public ResponseEntity<Void> deleteMyAddress() {
        User user = currentUserService.get();
        addressService.deleteAddressForUser(user.getId());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}")
    public ResponseEntity<AddressResponse> getAddressById(@PathVariable Long id) {
        User user = currentUserService.get();

        Address address = addressService.getAddressById(id);

        boolean isOwnAddress = user.getAddress() != null && user.getAddress().getId().equals(id);
        if (!isOwnAddress && !currentUserService.isAdmin()) {
            throw new ForbiddenException("Access denied.");
        }

        return ResponseEntity.ok(addressMapper.toAddressResponse(address));
    }
}
