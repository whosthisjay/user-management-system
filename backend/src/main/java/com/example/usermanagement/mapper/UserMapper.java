package com.example.usermanagement.mapper;

import com.example.usermanagement.dto.request.UserPatchRequestDto;
import com.example.usermanagement.dto.request.UserRequestDto;
import com.example.usermanagement.dto.response.UserResponseDto;
import com.example.usermanagement.entity.User;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;
import org.mapstruct.ReportingPolicy;

import java.util.ArrayList;
import java.util.List;

/**
 * MapStruct mapper for converting between {@link User} entities and DTOs.
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface UserMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "password", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    User toEntity(UserRequestDto requestDto);

    UserResponseDto toResponseDto(User user);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "password", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    void updateEntityFromDto(UserRequestDto requestDto, @MappingTarget User user);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "password", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    void patchEntityFromDto(UserPatchRequestDto patchDto, @MappingTarget User user);

    /**
     * Copies list values into a fresh mutable {@link ArrayList} so JPA collection proxies
     * are not leaked outside persistence boundaries.
     */
    default List<String> copyHobbies(List<String> hobbies) {
        return hobbies == null ? null : new ArrayList<>(hobbies);
    }
}
