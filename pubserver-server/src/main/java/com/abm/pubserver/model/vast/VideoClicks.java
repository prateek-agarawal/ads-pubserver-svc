package com.abm.pubserver.model.vast;

import com.abm.pubserver.model.vast.enums.ClickTracking;
import lombok.Data;

import javax.xml.bind.annotation.XmlAccessType;
import javax.xml.bind.annotation.XmlAccessorType;
import javax.xml.bind.annotation.XmlElement;
import javax.xml.bind.annotation.XmlType;
import java.util.List;

@Data
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "", propOrder = {
        "clickTracking"
})
public class VideoClicks {

    @XmlElement(name = "ClickTracking")
    protected List<ClickTracking> clickTracking;
}