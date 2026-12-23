package com.andr3yqq.cosmeticsshop.address;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface AddressMapper {
    AddressDTO toAddressDTO(Address address);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    Address toAddress(AddressDTO addressDTO);

    List<AddressDTO> toAddressDTOList(List<Address> addresses);

    List<Address> toAddressList(List<AddressDTO> addressDTOs);
}
