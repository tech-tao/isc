package com.techtao.isc.pdf.model;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class ExtractedPage {
    private final int pageNumber;
    private final String text;
}
