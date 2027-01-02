package com.depromeet.scoop.home.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@Entity
@Table(name = "sticker")
public class Sticker {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "name", nullable = false, length = 50)
    private String name;
    @Enumerated(EnumType.STRING)
    @Column(name = "first_sticker_mood", nullable = false, length = 50)
    private FirstStickerMood firstStickerMood;
    @Enumerated(EnumType.STRING)
    @Column(name = "second_sticker_mood", nullable = false, length = 50)
    private SecondStickerMood secondStickerMood;
    @Column(name = "sticker_url", nullable = false)
    private String stickerUrl;
    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private LocalDateTime createdAt;
    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;

    public Sticker(
            String name,
            FirstStickerMood firstStickerMood,
            SecondStickerMood secondStickerMood,
            String stickerUrl) {
        this.name = name;
        this.firstStickerMood = firstStickerMood;
        this.secondStickerMood = secondStickerMood;
        this.stickerUrl = stickerUrl;
    }
}
