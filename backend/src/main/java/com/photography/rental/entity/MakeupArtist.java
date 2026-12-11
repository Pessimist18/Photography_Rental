package com.photography.rental.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("makeup_artist")
public class MakeupArtist implements BookablePersonnel {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;

    private String avatar;

    private String description;

    /** 日服务费 */
    private BigDecimal dailyPrice;

    /** 服务押金，可为 0 */
    private BigDecimal deposit;

    /** AVAILABLE / UNAVAILABLE */
    private String status;

    @TableLogic
    private Integer deleted;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
