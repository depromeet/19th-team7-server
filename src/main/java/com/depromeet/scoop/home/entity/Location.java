package com.depromeet.scoop.home.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@Entity
@Table(name = "location")
public class Location {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "template_sticker_id", nullable = false, unique = true)
    private TemplateSticker templateSticker;

    @Column(name = "sticker_size", nullable = false)
    private double stickerSize;
    @Min(0)
    @Max(1)
    @Column(name = "location_x", nullable = false)
    private double locationX;
    @Min(0)
    @Max(1)
    @Column(name = "location_y", nullable = false)
    private double locationY;
    @Column(name = "location_rotate", nullable = false)
    private double locationRotate;

    public Long getTemplateStickerId() {
        return templateSticker.getId();
    }

    public String getStickerUrl() {
        return templateSticker.getStickerUrl();
    }
}
