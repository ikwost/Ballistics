Precision ballistic simulation requires modeling projectile aerodynamics, gravitational drop, flight time, and velocity decay to generate accurate trajectory tables and calculate scope turret zero adjustments (MOA / MIL clicks).

Prior challenges addressed:
1. **Sight-to-Bore Alignment**: Bullets exit the barrel below the optical line of sight (LOS). Firearm riser mounts (e.g. Lower 1/3, 1.93", Unity FAST) shift the initial vertical offset significantly ($y_0 = -h_{sight}$), requiring accurate initial bore angle ($\theta_{bore}$) solving.
2. **Real-Time Performance**: Numerical trajectory integration must compute within milliseconds on mobile CPUs without blocking the UI main thread.
3. **Angular vs Linear Units**: Zero correction requires precise trigonometry converting linear drop at range into angular scope clicks.
