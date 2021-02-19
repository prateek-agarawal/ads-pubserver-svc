package com.abm.pubserver.model.vast.enums;

import lombok.Data;

import javax.xml.bind.annotation.XmlAccessType;
import javax.xml.bind.annotation.XmlAccessorType;
import javax.xml.bind.annotation.XmlElement;
import javax.xml.bind.annotation.XmlType;
import java.util.List;


@Data
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "VideoClicks_type", propOrder = {
        "clickThrough",
        "clickTracking",
        "customClick"
})
public class VideoClicksType {

    @XmlElement(name = "ClickThrough")
    protected ClickTracking clickThrough;

    @XmlElement(name = "ClickTracking")
    protected List<ClickTracking> clickTracking;

    @XmlElement(name = "CustomClick")
    protected List<ClickTracking> customClick;
}
