package com.techtao.isc.rules.extraction;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class BuildingAttributes {
    Double floorAreaM2;           Integer floorAreaPage;
    Double ceilingHeightM;        Integer ceilingHeightPage;
    Double exitWidthM;            Integer exitWidthPage;
    Double stairWidthM;           Integer stairWidthPage;
    Double stairRiserHeightMm;    Integer stairRiserPage;
    Double stairTreadDepthMm;     Integer stairTreadPage;
    Double corridorHeightM;       Integer corridorHeightPage;
    Double stairHeadroomM;        Integer stairHeadroomPage;
    Double guardHeightM;          Integer guardHeightPage;
    Double roofSlopeDeg;          Integer roofSlopePage;
    Double roofOverhangM;         Integer roofOverhangPage;
    Boolean smokeDetector;        Integer smokeDetectorPage;
    Boolean coAlarm;              Integer coAlarmPage;
    Boolean egressWindow;         Integer egressWindowPage;
    Double egressOpeningM2;       Integer egressOpeningPage;
    Integer storeyCount;          Integer storeyCountPage;
    Double foundationDepthM;      Integer foundationDepthPage;
    Double heatingDesignTempC;    Integer heatingTempPage;
    Double bathroomVentilationL;  Integer ventilationPage;
}
