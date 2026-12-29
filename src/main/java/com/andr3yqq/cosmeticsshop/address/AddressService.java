package com.andr3yqq.cosmeticsshop.address;

public interface AddressService {
    Address createAddress(AddressRequest request);
    Address updateAddress(Long id, AddressRequest request);
    Address getAddressById(Long id);

    Address getAddressForUser(Long userId);
    Address createAddressForUser(Long userId, AddressRequest request);
    Address updateAddressForUser(Long userId, AddressRequest request);
    void deleteAddressForUser(Long userId);
}
