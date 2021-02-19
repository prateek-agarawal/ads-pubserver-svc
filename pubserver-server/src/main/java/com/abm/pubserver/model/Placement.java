package com.abm.pubserver.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

/**
 * Created by oleg.zhmak on 06.09.2020.
 */
@Data
@ToString
@AllArgsConstructor
@NoArgsConstructor
public class Placement {
    private Long id;
    private Integer abmAppPlacementId;
    private Integer parentAbmAppPlacementId;
    private String name;
    private Integer abmId;
    private Integer frequencyCapLimit;
    private Integer frequencyCapPeriod;
    private String adProductType;
    private Integer adsQuantity;

    private String rewardId;
    private String rewardUrl;
    private Integer rewardQuantity;
}
