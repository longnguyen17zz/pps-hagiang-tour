import { render, screen } from "@testing-library/react";
import { expect, test } from "vitest";
import Home from "./page";

test("home shows the site name and both languages", () => {
  render(<Home />);
  expect(screen.getAllByRole("heading", { level: 1 }).map((h) => h.textContent)).toEqual(["Hà Giang Atlas"]);
  expect(screen.getByText("Bản đồ và cẩm nang Hà Giang")).toBeTruthy();
  expect(screen.getByText("Map and guide to Hà Giang").lang).toBe("en");
});
