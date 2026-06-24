package com.ajmayen.softwaregazehr.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "expenses")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Expense extends BaseEntity{

    @Column(name = "bill_type", nullable = false, length = 120)
    private String billType;

    @Column(name = "amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal amount;

    @Column(name = "comment", columnDefinition = "TEXT")
    private String comment;

    @Column(name = "tag", length = 80)
    @Enumerated(EnumType.STRING)
    private ExpenseTag tag;

    @Column(name = "expense_date", nullable = false)
    private LocalDate date;

    @JsonIgnore
    @Lob
    @Column(name = "screenshot", columnDefinition = "BYTEA")
    @JdbcTypeCode(SqlTypes.BINARY)
    private byte[] screenshot;

    @Column(name = "image_type", length = 100)
    private String imageType;

    @Column(name = "file_name")
    private String fileName;

    @Column(name = "file_size")
    private Long fileSize;

}
