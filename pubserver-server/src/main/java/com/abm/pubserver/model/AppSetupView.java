package com.abm.pubserver.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.util.Map;

@ToString
@Data
@AllArgsConstructor
@NoArgsConstructor
public class AppSetupView {
    Map<String, AppSetupResult> appSetupResultMap;
}
