package com.example.usermanagement.mapper;

import com.example.usermanagement.dto.request.CountryRequestDto;
import com.example.usermanagement.dto.request.StateRequestDto;
import com.example.usermanagement.dto.response.CountryResponseDto;
import com.example.usermanagement.dto.response.StateResponseDto;
import com.example.usermanagement.entity.Country;
import com.example.usermanagement.entity.State;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

/**
 * MapStruct mapper for {@link Country} and {@link State} master entities and DTOs.
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface MasterMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    Country toCountryEntity(CountryRequestDto requestDto);

    CountryResponseDto toCountryResponseDto(Country country);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    void updateCountryFromDto(CountryRequestDto requestDto, @MappingTarget Country country);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "country", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    State toStateEntity(StateRequestDto requestDto);

    @Mapping(source = "country.id", target = "countryId")
    @Mapping(source = "country.name", target = "countryName")
    @Mapping(source = "country.code", target = "countryCode")
    StateResponseDto toStateResponseDto(State state);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "country", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    void updateStateFromDto(StateRequestDto requestDto, @MappingTarget State state);
}
