package com.techtao.isc.rules.extraction;

import com.techtao.isc.pdf.model.ExtractedPage;
import com.techtao.isc.pdf.model.PdfExtractionResult;
import org.springframework.stereotype.Component;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class BuildingAttributeExtractor {

    private static final Pattern P_EXIT_WIDTH    = Pattern.compile("(?i)exit\\s+width[\\s:=]*([0-9]+(?:\\.[0-9]+)?)\\s*(mm|m)\\b");
    private static final Pattern P_STAIR_WIDTH   = Pattern.compile("(?i)stair(?:case)?\\s+width[\\s:=]*([0-9]+(?:\\.[0-9]+)?)\\s*(mm|m)\\b");
    private static final Pattern P_STAIR_RISER   = Pattern.compile("(?i)riser(?:\\s+height)?[\\s:=]*([0-9]+(?:\\.[0-9]+)?)\\s*(mm|m)\\b");
    private static final Pattern P_STAIR_TREAD   = Pattern.compile("(?i)tread(?:\\s+depth)?[\\s:=]*([0-9]+(?:\\.[0-9]+)?)\\s*(mm|m)\\b");
    private static final Pattern P_CORRIDOR_H    = Pattern.compile("(?i)corridor\\s+(?:clear\\s+)?height[\\s:=]*([0-9]+(?:\\.[0-9]+)?)\\s*m\\b");
    private static final Pattern P_HEADROOM      = Pattern.compile("(?i)(?:stair\\s+)?headroom[\\s:=]*([0-9]+(?:\\.[0-9]+)?)\\s*(mm|m)\\b");
    private static final Pattern P_GUARD_H       = Pattern.compile("(?i)(?:guard|railing)\\s+height[\\s:=]*([0-9]+(?:\\.[0-9]+)?)\\s*m\\b");
    private static final Pattern P_ROOF_SLOPE    = Pattern.compile("(?i)roof\\s+slope[\\s:=]*([0-9]+(?:\\.[0-9]+)?)\\s*(?:deg|°|degrees)");
    private static final Pattern P_ROOF_OVERHANG = Pattern.compile("(?i)overhang[\\s:=]*([0-9]+(?:\\.[0-9]+)?)\\s*(mm|m)\\b");
    private static final Pattern P_FOUNDATION    = Pattern.compile("(?i)(?:foundation|footing)\\s+depth[\\s:=]*([0-9]+(?:\\.[0-9]+)?)\\s*m\\b");
    private static final Pattern P_EGRESS_AREA   = Pattern.compile("(?i)egress\\s+opening[\\s:=]*([0-9]+(?:\\.[0-9]+)?)\\s*m[²2]");
    private static final Pattern P_CEILING_H     = Pattern.compile("(?i)ceiling\\s+height[\\s:=]*([0-9]+(?:\\.[0-9]+)?)\\s*m\\b");
    private static final Pattern P_FLOOR_AREA    = Pattern.compile("(?i)(?:floor|gross)\\s+area[\\s:=]*([0-9]+(?:\\.[0-9]+)?)\\s*m[²2]");
    private static final Pattern P_STOREY        = Pattern.compile("(?i)([0-9]+)[-\\s]store(?:y|ys|ies)");
    private static final Pattern P_HEATING_TEMP  = Pattern.compile("(?i)(?:interior|indoor|maintained)\\s+(?:design\\s+)?temp(?:erature)?[\\s:=]*(-?[0-9]+(?:\\.[0-9]+)?)\\s*°?[cC]");
    private static final Pattern P_BATH_VENT     = Pattern.compile("(?i)bath(?:room)?\\s+vent(?:ilation)?[\\s:=]*([0-9]+(?:\\.[0-9]+)?)\\s*[lL]/s");
    private static final Pattern P_SMOKE         = Pattern.compile("(?i)smoke\\s+(?:detector|alarm)");
    private static final Pattern P_CO_ALARM      = Pattern.compile("(?i)(?:carbon\\s+monoxide|\\bco\\b)\\s+(?:detector|alarm)");
    private static final Pattern P_EGRESS_WIN    = Pattern.compile("(?i)egress\\s+window");

    public BuildingAttributes extract(PdfExtractionResult pdf) {
        Double exitWidthM = null;        Integer exitWidthPage = null;
        Double stairWidthM = null;       Integer stairWidthPage = null;
        Double stairRiserMm = null;      Integer stairRiserPage = null;
        Double stairTreadMm = null;      Integer stairTreadPage = null;
        Double corridorHeightM = null;   Integer corridorHeightPage = null;
        Double stairHeadroomM = null;    Integer stairHeadroomPage = null;
        Double guardHeightM = null;      Integer guardHeightPage = null;
        Double roofSlopeDeg = null;      Integer roofSlopePage = null;
        Double roofOverhangM = null;     Integer roofOverhangPage = null;
        Double foundationDepthM = null;  Integer foundationDepthPage = null;
        Double egressOpeningM2 = null;   Integer egressOpeningPage = null;
        Double ceilingHeightM = null;    Integer ceilingHeightPage = null;
        Double floorAreaM2 = null;       Integer floorAreaPage = null;
        Integer storeyCount = null;      Integer storeyCountPage = null;
        Double heatingTempC = null;      Integer heatingTempPage = null;
        Double bathroomVentL = null;     Integer ventilationPage = null;
        Boolean smokeDetector = null;    Integer smokeDetectorPage = null;
        Boolean coAlarm = null;          Integer coAlarmPage = null;
        Boolean egressWindow = null;     Integer egressWindowPage = null;

        for (ExtractedPage page : pdf.getPages()) {
            String t = page.getText();
            int p = page.getPageNumber();
            Matcher m;

            if (exitWidthM == null    && (m = P_EXIT_WIDTH.matcher(t)).find())
                { exitWidthM = toM(m.group(1), m.group(2));     exitWidthPage = p; }
            if (stairWidthM == null   && (m = P_STAIR_WIDTH.matcher(t)).find())
                { stairWidthM = toM(m.group(1), m.group(2));    stairWidthPage = p; }
            if (stairRiserMm == null  && (m = P_STAIR_RISER.matcher(t)).find())
                { stairRiserMm = toMm(m.group(1), m.group(2));  stairRiserPage = p; }
            if (stairTreadMm == null  && (m = P_STAIR_TREAD.matcher(t)).find())
                { stairTreadMm = toMm(m.group(1), m.group(2));  stairTreadPage = p; }
            if (corridorHeightM == null && (m = P_CORRIDOR_H.matcher(t)).find())
                { corridorHeightM = d(m.group(1));               corridorHeightPage = p; }
            if (stairHeadroomM == null && (m = P_HEADROOM.matcher(t)).find())
                { stairHeadroomM = toM(m.group(1), m.group(2)); stairHeadroomPage = p; }
            if (guardHeightM == null  && (m = P_GUARD_H.matcher(t)).find())
                { guardHeightM = d(m.group(1));                  guardHeightPage = p; }
            if (roofSlopeDeg == null  && (m = P_ROOF_SLOPE.matcher(t)).find())
                { roofSlopeDeg = d(m.group(1));                  roofSlopePage = p; }
            if (roofOverhangM == null && (m = P_ROOF_OVERHANG.matcher(t)).find())
                { roofOverhangM = toM(m.group(1), m.group(2));  roofOverhangPage = p; }
            if (foundationDepthM == null && (m = P_FOUNDATION.matcher(t)).find())
                { foundationDepthM = d(m.group(1));              foundationDepthPage = p; }
            if (egressOpeningM2 == null && (m = P_EGRESS_AREA.matcher(t)).find())
                { egressOpeningM2 = d(m.group(1));               egressOpeningPage = p; }
            if (ceilingHeightM == null && (m = P_CEILING_H.matcher(t)).find())
                { ceilingHeightM = d(m.group(1));                ceilingHeightPage = p; }
            if (floorAreaM2 == null   && (m = P_FLOOR_AREA.matcher(t)).find())
                { floorAreaM2 = d(m.group(1));                   floorAreaPage = p; }
            if (storeyCount == null   && (m = P_STOREY.matcher(t)).find())
                { storeyCount = Integer.parseInt(m.group(1));    storeyCountPage = p; }
            if (heatingTempC == null  && (m = P_HEATING_TEMP.matcher(t)).find())
                { heatingTempC = d(m.group(1));                  heatingTempPage = p; }
            if (bathroomVentL == null && (m = P_BATH_VENT.matcher(t)).find())
                { bathroomVentL = d(m.group(1));                 ventilationPage = p; }
            if (smokeDetector == null && P_SMOKE.matcher(t).find())
                { smokeDetector = true;                          smokeDetectorPage = p; }
            if (coAlarm == null       && P_CO_ALARM.matcher(t).find())
                { coAlarm = true;                                coAlarmPage = p; }
            if (egressWindow == null  && P_EGRESS_WIN.matcher(t).find())
                { egressWindow = true;                           egressWindowPage = p; }
        }

        return BuildingAttributes.builder()
            .exitWidthM(exitWidthM).exitWidthPage(exitWidthPage)
            .stairWidthM(stairWidthM).stairWidthPage(stairWidthPage)
            .stairRiserHeightMm(stairRiserMm).stairRiserPage(stairRiserPage)
            .stairTreadDepthMm(stairTreadMm).stairTreadPage(stairTreadPage)
            .corridorHeightM(corridorHeightM).corridorHeightPage(corridorHeightPage)
            .stairHeadroomM(stairHeadroomM).stairHeadroomPage(stairHeadroomPage)
            .guardHeightM(guardHeightM).guardHeightPage(guardHeightPage)
            .roofSlopeDeg(roofSlopeDeg).roofSlopePage(roofSlopePage)
            .roofOverhangM(roofOverhangM).roofOverhangPage(roofOverhangPage)
            .foundationDepthM(foundationDepthM).foundationDepthPage(foundationDepthPage)
            .egressOpeningM2(egressOpeningM2).egressOpeningPage(egressOpeningPage)
            .ceilingHeightM(ceilingHeightM).ceilingHeightPage(ceilingHeightPage)
            .floorAreaM2(floorAreaM2).floorAreaPage(floorAreaPage)
            .storeyCount(storeyCount).storeyCountPage(storeyCountPage)
            .heatingDesignTempC(heatingTempC).heatingTempPage(heatingTempPage)
            .bathroomVentilationL(bathroomVentL).ventilationPage(ventilationPage)
            .smokeDetector(smokeDetector).smokeDetectorPage(smokeDetectorPage)
            .coAlarm(coAlarm).coAlarmPage(coAlarmPage)
            .egressWindow(egressWindow).egressWindowPage(egressWindowPage)
            .build();
    }

    private static double d(String v) { return Double.parseDouble(v); }
    private static double toM(String v, String unit) {
        double val = d(v); return "mm".equalsIgnoreCase(unit) ? val / 1000.0 : val;
    }
    private static double toMm(String v, String unit) {
        double val = d(v); return "m".equalsIgnoreCase(unit) ? val * 1000.0 : val;
    }
}
