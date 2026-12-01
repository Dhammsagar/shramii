import type { LatLng } from '../../types';

// Fake moving point (allowed by the assignment instead of real GPS). Starts in central Pune.
const START: LatLng = { lat: 18.5204, lng: 73.8567 };
const STEP = 0.0004; // ~45 m per update

export function simulatedPoint(step: number): LatLng {
  return {
    lat: Number((START.lat + step * STEP).toFixed(6)),
    lng: Number((START.lng + step * STEP * 0.8).toFixed(6)),
  };
}
