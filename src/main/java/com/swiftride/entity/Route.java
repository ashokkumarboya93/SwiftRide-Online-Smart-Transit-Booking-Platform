package com.swiftride.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import lombok.*;

/**
 * Route entity representing a travel route between two cities.
 */
@Entity
@Table(name = "routes")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Route {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Source city is required")
    @Column(name = "source_city", nullable = false)
    private String sourceCity;

    @NotBlank(message = "Destination city is required")
    @Column(name = "destination_city", nullable = false)
    private String destinationCity;

    @Column(nullable = false)
    private Double distance;

    @Column(nullable = false)
    private String duration;

    @Column(nullable = false)
    @Builder.Default
    private String status = "ACTIVE";
}
