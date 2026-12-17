package com.example.ui.map

/**
 * Custom SkyTrace Dark Radar MapLibre v8 Style JSON backed by OpenFreeMap's
 * free OpenMapTiles vector source (`https://tiles.openfreemap.org/planet`) and
 * Noto Sans font glyphs (`https://tiles.openfreemap.org/fonts/{fontstack}/{range}.pbf`).
 *
 * Palette (swapped land & sea for high-contrast obsidian landmasses):
 * - Landmass (Background): #07090D
 * - Water / Sea: #1D1F26
 * - Urban / Landuse: #0D0F15
 * - Borders / Runways: #353A4A / #454959
 * - Subtle Roads: #141720 / #1C202B
 * - Muted Place Labels: #686B78 / #8B8E9B
 */
object OpenFreeMapStyle {
    fun styleJson(darkTheme: Boolean): String = if (darkTheme) STYLE_JSON else LIGHT_STYLE_JSON

    val STYLE_JSON: String = """
{
  "version": 8,
  "name": "FlightTracker OpenFreeMap Dark Radar",
  "sources": {
    "openmaptiles": {
      "type": "vector",
      "url": "https://tiles.openfreemap.org/planet"
    }
  },
  "glyphs": "https://tiles.openfreemap.org/fonts/{fontstack}/{range}.pbf",
  "layers": [
    {
      "id": "background",
      "type": "background",
      "paint": {
        "background-color": "#07090D"
      }
    },
    {
      "id": "landcover_ice",
      "type": "fill",
      "source": "openmaptiles",
      "source-layer": "landcover",
      "filter": ["==", "class", "ice"],
      "paint": {
        "fill-color": "#10131B"
      }
    },
    {
      "id": "landuse_urban",
      "type": "fill",
      "source": "openmaptiles",
      "source-layer": "landuse",
      "minzoom": 6,
      "filter": ["in", "class", "residential", "commercial", "industrial", "suburb"],
      "paint": {
        "fill-color": "#0D0F15",
        "fill-opacity": 0.85
      }
    },
    {
      "id": "water",
      "type": "fill",
      "source": "openmaptiles",
      "source-layer": "water",
      "paint": {
        "fill-color": "#1D1F26"
      }
    },
    {
      "id": "waterway",
      "type": "line",
      "source": "openmaptiles",
      "source-layer": "waterway",
      "minzoom": 8,
      "paint": {
        "line-color": "#1D1F26",
        "line-width": ["interpolate", ["linear"], ["zoom"], 8, 0.6, 14, 2.0]
      }
    },
    {
      "id": "aeroway_apron",
      "type": "fill",
      "source": "openmaptiles",
      "source-layer": "aeroway",
      "minzoom": 10,
      "filter": ["==", ["geometry-type"], "Polygon"],
      "paint": {
        "fill-color": "#13161F"
      }
    },
    {
      "id": "aeroway_runway",
      "type": "line",
      "source": "openmaptiles",
      "source-layer": "aeroway",
      "minzoom": 9,
      "filter": ["==", "class", "runway"],
      "paint": {
        "line-color": "#454959",
        "line-width": ["interpolate", ["linear"], ["zoom"], 9, 1.5, 13, 6.0]
      }
    },
    {
      "id": "aeroway_taxiway",
      "type": "line",
      "source": "openmaptiles",
      "source-layer": "aeroway",
      "minzoom": 11,
      "filter": ["==", "class", "taxiway"],
      "paint": {
        "line-color": "#242834",
        "line-width": ["interpolate", ["linear"], ["zoom"], 11, 0.8, 15, 2.5]
      }
    },
    {
      "id": "roads_minor",
      "type": "line",
      "source": "openmaptiles",
      "source-layer": "transportation",
      "minzoom": 11,
      "filter": ["in", "class", "minor", "service", "tertiary"],
      "paint": {
        "line-color": "#141720",
        "line-width": ["interpolate", ["linear"], ["zoom"], 11, 0.5, 15, 1.5]
      }
    },
    {
      "id": "roads_major",
      "type": "line",
      "source": "openmaptiles",
      "source-layer": "transportation",
      "minzoom": 7,
      "filter": ["in", "class", "motorway", "trunk", "primary", "secondary"],
      "paint": {
        "line-color": "#1C202B",
        "line-width": ["interpolate", ["linear"], ["zoom"], 7, 0.6, 14, 2.2]
      }
    },
    {
      "id": "buildings",
      "type": "fill",
      "source": "openmaptiles",
      "source-layer": "building",
      "minzoom": 13,
      "paint": {
        "fill-color": "#13161E",
        "fill-opacity": 0.78
      }
    },
    {
      "id": "buildings_3d",
      "type": "fill-extrusion",
      "source": "openmaptiles",
      "source-layer": "building",
      "minzoom": 12,
      "layout": {
        "visibility": "none"
      },
      "paint": {
        "fill-extrusion-color": "#1D202B",
        "fill-extrusion-height": ["coalesce", ["get", "render_height"], 14],
        "fill-extrusion-base": ["coalesce", ["get", "render_min_height"], 0],
        "fill-extrusion-opacity": 0.85
      }
    },
    {
      "id": "boundary_state",
      "type": "line",
      "source": "openmaptiles",
      "source-layer": "boundary",
      "minzoom": 4,
      "filter": ["all", [">=", "admin_level", 4], ["!=", "maritime", 1]],
      "paint": {
        "line-color": "#232733",
        "line-width": 0.8,
        "line-dasharray": [3, 3]
      }
    },
    {
      "id": "boundary_country",
      "type": "line",
      "source": "openmaptiles",
      "source-layer": "boundary",
      "filter": ["all", ["==", "admin_level", 2], ["!=", "maritime", 1]],
      "paint": {
        "line-color": "#353A4A",
        "line-width": ["interpolate", ["linear"], ["zoom"], 1, 0.6, 6, 1.2]
      }
    },
    {
      "id": "place_city",
      "type": "symbol",
      "source": "openmaptiles",
      "source-layer": "place",
      "minzoom": 4,
      "filter": ["in", "class", "city", "town"],
      "layout": {
        "text-field": ["coalesce", ["get", "name:en"], ["get", "name:latin"], ["get", "name"]],
        "text-font": ["Noto Sans Regular"],
        "text-size": ["interpolate", ["linear"], ["zoom"], 4, 10, 10, 13],
        "text-max-width": 8
      },
      "paint": {
        "text-color": "#8B8E9B",
        "text-halo-color": "#07090D",
        "text-halo-width": 1.2
      }
    },
    {
      "id": "place_country",
      "type": "symbol",
      "source": "openmaptiles",
      "source-layer": "place",
      "maxzoom": 6,
      "filter": ["==", "class", "country"],
      "layout": {
        "text-field": ["coalesce", ["get", "name:en"], ["get", "name:latin"], ["get", "name"]],
        "text-font": ["Noto Sans Bold"],
        "text-size": ["interpolate", ["linear"], ["zoom"], 1, 9, 5, 12],
        "text-transform": "uppercase",
        "text-letter-spacing": 0.12
      },
      "paint": {
        "text-color": "#686B78",
        "text-halo-color": "#07090D",
        "text-halo-width": 1.2
      }
    }
  ]
}
"""

    val LIGHT_STYLE_JSON: String = """
{
  "version": 8,
  "name": "FlightTracker OpenFreeMap Daylight Chart",
  "sources": {
    "openmaptiles": {
      "type": "vector",
      "url": "https://tiles.openfreemap.org/planet"
    }
  },
  "glyphs": "https://tiles.openfreemap.org/fonts/{fontstack}/{range}.pbf",
  "layers": [
    {
      "id": "background",
      "type": "background",
      "paint": {
        "background-color": "#F4F6F8"
      }
    },
    {
      "id": "landcover_ice",
      "type": "fill",
      "source": "openmaptiles",
      "source-layer": "landcover",
      "filter": ["==", "class", "ice"],
      "paint": {
        "fill-color": "#E8EEF5"
      }
    },
    {
      "id": "landuse_urban",
      "type": "fill",
      "source": "openmaptiles",
      "source-layer": "landuse",
      "minzoom": 6,
      "filter": ["in", "class", "residential", "commercial", "industrial", "suburb"],
      "paint": {
        "fill-color": "#EAEFF5",
        "fill-opacity": 0.85
      }
    },
    {
      "id": "water",
      "type": "fill",
      "source": "openmaptiles",
      "source-layer": "water",
      "paint": {
        "fill-color": "#D6E4F0"
      }
    },
    {
      "id": "waterway",
      "type": "line",
      "source": "openmaptiles",
      "source-layer": "waterway",
      "minzoom": 8,
      "paint": {
        "line-color": "#C5D9EB",
        "line-width": ["interpolate", ["linear"], ["zoom"], 8, 0.6, 14, 2.0]
      }
    },
    {
      "id": "aeroway_apron",
      "type": "fill",
      "source": "openmaptiles",
      "source-layer": "aeroway",
      "minzoom": 10,
      "filter": ["==", ["geometry-type"], "Polygon"],
      "paint": {
        "fill-color": "#E2E8F0"
      }
    },
    {
      "id": "aeroway_runway",
      "type": "line",
      "source": "openmaptiles",
      "source-layer": "aeroway",
      "minzoom": 9,
      "filter": ["==", "class", "runway"],
      "paint": {
        "line-color": "#64748B",
        "line-width": ["interpolate", ["linear"], ["zoom"], 9, 1.5, 13, 6.0]
      }
    },
    {
      "id": "aeroway_taxiway",
      "type": "line",
      "source": "openmaptiles",
      "source-layer": "aeroway",
      "minzoom": 11,
      "filter": ["==", "class", "taxiway"],
      "paint": {
        "line-color": "#94A3B8",
        "line-width": ["interpolate", ["linear"], ["zoom"], 11, 0.8, 15, 2.5]
      }
    },
    {
      "id": "roads_minor",
      "type": "line",
      "source": "openmaptiles",
      "source-layer": "transportation",
      "minzoom": 11,
      "filter": ["in", "class", "minor", "service", "tertiary"],
      "paint": {
        "line-color": "#E2E8F0",
        "line-width": ["interpolate", ["linear"], ["zoom"], 11, 0.5, 15, 1.5]
      }
    },
    {
      "id": "roads_major",
      "type": "line",
      "source": "openmaptiles",
      "source-layer": "transportation",
      "minzoom": 7,
      "filter": ["in", "class", "motorway", "trunk", "primary", "secondary"],
      "paint": {
        "line-color": "#CBD5E1",
        "line-width": ["interpolate", ["linear"], ["zoom"], 7, 0.6, 14, 2.2]
      }
    },
    {
      "id": "buildings",
      "type": "fill",
      "source": "openmaptiles",
      "source-layer": "building",
      "minzoom": 13,
      "paint": {
        "fill-color": "#DCE3EC",
        "fill-opacity": 0.78
      }
    },
    {
      "id": "buildings_3d",
      "type": "fill-extrusion",
      "source": "openmaptiles",
      "source-layer": "building",
      "minzoom": 12,
      "layout": {
        "visibility": "none"
      },
      "paint": {
        "fill-extrusion-color": "#CBD5E1",
        "fill-extrusion-height": ["coalesce", ["get", "render_height"], 14],
        "fill-extrusion-base": ["coalesce", ["get", "render_min_height"], 0],
        "fill-extrusion-opacity": 0.85
      }
    },
    {
      "id": "boundary_state",
      "type": "line",
      "source": "openmaptiles",
      "source-layer": "boundary",
      "minzoom": 4,
      "filter": ["all", [">=", "admin_level", 4], ["!=", "maritime", 1]],
      "paint": {
        "line-color": "#CBD5E1",
        "line-width": 0.8,
        "line-dasharray": [3, 3]
      }
    },
    {
      "id": "boundary_country",
      "type": "line",
      "source": "openmaptiles",
      "source-layer": "boundary",
      "filter": ["all", ["==", "admin_level", 2], ["!=", "maritime", 1]],
      "paint": {
        "line-color": "#94A3B8",
        "line-width": ["interpolate", ["linear"], ["zoom"], 1, 0.6, 6, 1.2]
      }
    },
    {
      "id": "place_city",
      "type": "symbol",
      "source": "openmaptiles",
      "source-layer": "place",
      "minzoom": 4,
      "filter": ["in", "class", "city", "town"],
      "layout": {
        "text-field": ["coalesce", ["get", "name:en"], ["get", "name:latin"], ["get", "name"]],
        "text-font": ["Noto Sans Regular"],
        "text-size": ["interpolate", ["linear"], ["zoom"], 4, 10, 10, 13],
        "text-max-width": 8
      },
      "paint": {
        "text-color": "#475569",
        "text-halo-color": "#F4F6F8",
        "text-halo-width": 1.2
      }
    },
    {
      "id": "place_country",
      "type": "symbol",
      "source": "openmaptiles",
      "source-layer": "place",
      "maxzoom": 6,
      "filter": ["==", "class", "country"],
      "layout": {
        "text-field": ["coalesce", ["get", "name:en"], ["get", "name:latin"], ["get", "name"]],
        "text-font": ["Noto Sans Bold"],
        "text-size": ["interpolate", ["linear"], ["zoom"], 1, 9, 5, 12],
        "text-transform": "uppercase",
        "text-letter-spacing": 0.12
      },
      "paint": {
        "text-color": "#64748B",
        "text-halo-color": "#F4F6F8",
        "text-halo-width": 1.2
      }
    }
  ]
}
"""
}
