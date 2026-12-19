//package com.personal.bluegauge.core.converters;
//
//import com.personal.bluegauge.persistence.entities.Dam;
//import com.personal.bluegauge.restapi.operations.models.DamData;
//import org.jspecify.annotations.NonNull;
//import org.springframework.core.convert.converter.Converter;
//import org.springframework.stereotype.Component;
//
//@Component
//public class DamToDamData implements Converter<Dam, DamData> {
//
//    @Override
//    public @NonNull DamData convert(Dam source) {
//        return DamData
//                .builder()
//                .basinCode(source.getBasinCode().getLocalizedCode())
//                .damName(source.getCode().getLocalizedName())
//                .totalVolume(source.getTotalVolume())
//                .deadVolume(source.getDeadVolume())
//                .build();
//    }
//}
