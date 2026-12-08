package org.example;

import scales.dev.SpreadsheetUtil;
import scales.dev.Workbook;
import scales.dev.Worksheet;
import scales.dev.exportproducts.ExportProducts;

import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.*;

// code tossed together from https://github.com/My-Exotic-Fruit-Work/Sales-Stats
public class Main {
  private static final Instant MIN_DATE = LocalDate.of(2026, 1, 1)
          .atStartOfDay().toInstant(ZoneOffset.UTC);

  public static void main(String[] args) {
    Path salesFile = Path.of(args[0]);

    // todo: spreadsheet util should have a "readSheet" and "writeSheet" function
    Worksheet sales = (Worksheet) SpreadsheetUtil.read(salesFile, true)
            .worksheets.values().toArray()[0];

    HashMap<String, Product> productsSold = new HashMap<>();

    for (Map<String, String> row : sales.rows) {
      String rowCreatedTime = row.get("createdTime");
      // ignores irrelevant sale data
      if (rowCreatedTime.isEmpty() || Instant.parse(rowCreatedTime).isAfter(MIN_DATE)) {
        String name = getName(row.get("productName"));
        productsSold.putIfAbsent(name, new Product(0,0));
        Product details = productsSold.get(name);

        int quantity = Integer.parseInt(row.get("productQuantity"));
        details.quantity += quantity;
        details.price += Double.parseDouble(row.get("productPrice")) * quantity;
      }
      else break;
    }
    System.out.println("Parsed relevant sales");

    ExportProducts.exportAllProducts(false);
    Path productsFile = Path.of("./products.csv");
    Worksheet products = (Worksheet) SpreadsheetUtil.read(productsFile, true)
            .worksheets.values().toArray()[0];
    System.out.println("Parsed product data");

    Map<String, Worksheet> worksheets = new LinkedHashMap<>();

    Worksheet overall = new Worksheet(new ArrayList<>());
    worksheets.put("Overall", overall);

    for (Map<String, String> row : products.rows) {
      String action = row.get("Action");
      if (!action.equals("Add Product")) continue;

      String name = getName(row.get("Name"));
      if (productsSold.containsKey(name)) continue;

      Map<String, String> productStatsMap = new LinkedHashMap<>();
      productStatsMap.put("Name", name);
      overall.rows.add(productStatsMap);
    }

    SpreadsheetUtil.write(salesFile.getParent().resolve("zero-sales.csv"), new Workbook(worksheets));
  }

  private static String getName(String name) {
    return name
            .replaceAll("[^A-Za-z0-9()'\"]", " ")
            .replaceAll("\\s+", " ");
  }

  private static class Product {
    public int quantity;
    public double price;

    public Product(int quantity, double price) {
      this.quantity = quantity;
      this.price = price;
    }
  }
}