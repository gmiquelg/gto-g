package com.gtog.study;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/** Stores {@link Action} as its lowercase value, matching the database check constraint. */
@Converter(autoApply = true)
class ActionConverter implements AttributeConverter<Action, String> {

    @Override
    public String convertToDatabaseColumn(Action action) {
        return action == null ? null : action.value();
    }

    @Override
    public Action convertToEntityAttribute(String value) {
        return value == null ? null : Action.fromValue(value);
    }
}
