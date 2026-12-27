package com.pms.doctor.repository;

import com.pms.doctor.model.Doctor;
import jakarta.persistence.criteria.Predicate;
import java.util.Locale;
import java.util.stream.Stream;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.springframework.data.jpa.domain.Specification;

/** Finds doctors by what someone types, such as "mary cardio". */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class DoctorSearch {

  /** Each word must be in the title, a name or the speciality. Without words, everyone matches. */
  public static Specification<Doctor> matching(String text) {
    return Specification.allOf(
        Stream.ofNullable(text)
            .flatMap(value -> Stream.of(value.toLowerCase(Locale.ROOT).split("[\\s,]+")))
            .filter(word -> !word.isEmpty())
            .map(DoctorSearch::hasWord)
            .toList());
  }

  private static Specification<Doctor> hasWord(String word) {
    return (doctor, query, builder) ->
        builder.or(
            Stream.of(
                    doctor.<String>get("title"),
                    doctor.<String>get("firstName"),
                    doctor.<String>get("lastName"),
                    doctor.get("speciality").<String>get("description"))
                .map(field -> builder.like(builder.lower(field), "%" + word + "%"))
                .toArray(Predicate[]::new));
  }
}
