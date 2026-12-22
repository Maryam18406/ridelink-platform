from fastapi import FastAPI
from app.logger import logger

app = FastAPI(title="RideLink Ride & Delivery Platform")


@app.get("/health")
def health_check():
    logger.info("Health check endpoint called")
    return {"status": "ok", "service": "ridelink"}
