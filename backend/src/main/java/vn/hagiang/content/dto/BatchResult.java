package vn.hagiang.content.dto;

import java.util.List;

/** refused: one line per item that was not published, with the reason. */
public record BatchResult(int published, List<String> refused) {
}
