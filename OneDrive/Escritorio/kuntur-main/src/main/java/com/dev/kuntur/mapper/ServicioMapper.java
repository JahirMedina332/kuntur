package com.dev.kuntur.mapper;

import com.dev.kuntur.DTO.ServicioDTO;
import com.dev.kuntur.model.Servicio;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

import java.util.List;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface ServicioMapper {

    ServicioDTO toDto(Servicio servicio);

    @Mapping(target = "fechaCreacion", ignore = true)
    Servicio toEntity(ServicioDTO dto);

    List<ServicioDTO> toDtoList(List<Servicio> servicios);
}
