package model;

import com.creditdatamw.zerocell.annotation.Column;
import lombok.Data;

@Data
public class DOI {

    @Column(index = 0, name = "Unit ID")
    private String unitId;

    @Column(index = 1, name = "Unit Title")
    private String unitTitle;

    @Column(index = 2, name = "DOI")
    private String doi;

}