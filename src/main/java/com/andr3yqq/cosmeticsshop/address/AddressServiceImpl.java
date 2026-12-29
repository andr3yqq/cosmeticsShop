package com.andr3yqq.cosmeticsshop.address;

import com.andr3yqq.cosmeticsshop.exception.NotFoundException;
import com.andr3yqq.cosmeticsshop.user.User;
import com.andr3yqq.cosmeticsshop.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class AddressServiceImpl implements AddressService {

    private final AddressRepository addressRepository;
    private final UserRepository userRepository;
    private final AddressMapper addressMapper;

    @Override
    public Address createAddress(AddressRequest request) {
        Address address = addressMapper.toAddress(request);
        return addressRepository.save(address);
    }

    @Override
    public Address updateAddress(Long id, AddressRequest request) {
        if (id == null) {
            throw new IllegalArgumentException("Address ID cannot be null for updates");
        }
        Address existingAddress = addressRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Address not found with id: " + id));

        existingAddress.setStreetLine1(request.streetLine1());
        existingAddress.setStreetLine2(request.streetLine2());
        existingAddress.setCity(request.city());
        existingAddress.setState(request.state());
        existingAddress.setZipcode(request.zipcode());
        existingAddress.setCountry(request.country());

        return addressRepository.save(existingAddress);
    }

    @Override
    public Address getAddressById(Long id) {
        return addressRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Address not found with id: " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public Address getAddressForUser(Long userId) {
        return addressRepository.findByUserId(userId)
                .orElseThrow(() -> new NotFoundException("Address not found."));
    }

    @Override
    public Address createAddressForUser(Long userId, AddressRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found with id: " + userId));
        Address address = addressMapper.toAddress(request);
        Address savedAddress = addressRepository.save(address);
        Address previousAddress = user.getAddress();
        user.setAddress(savedAddress);
        userRepository.save(user);
        if (previousAddress != null) {
            addressRepository.delete(previousAddress);
        }
        return savedAddress;
    }

    @Override
    public Address updateAddressForUser(Long userId, AddressRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found with id: " + userId));
        
        Address address = user.getAddress();
        if (address == null) {
            return createAddressForUser(userId, request);
        }

        address.setStreetLine1(request.streetLine1());
        address.setStreetLine2(request.streetLine2());
        address.setCity(request.city());
        address.setState(request.state());
        address.setZipcode(request.zipcode());
        address.setCountry(request.country());

        return addressRepository.save(address);
    }

    @Override
    public void deleteAddressForUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found with id: " + userId));
        
        Address address = user.getAddress();
        if (address != null) {
            user.setAddress(null);
            userRepository.save(user);
            addressRepository.delete(address);
        }
    }
}
