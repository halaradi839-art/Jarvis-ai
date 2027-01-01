import SwiftUI

struct SuitCanvasView: View {
    let suit: JarvisSuit
    var isSpeaking: Bool = false
    var isListening: Bool = false
    var animated: Bool = true

    var body: some View {
        if animated {
            TimelineView(.animation(minimumInterval: 1.0 / 30.0)) { timeline in
                let t = timeline.date.timeIntervalSinceReferenceDate
                Canvas { context, size in
                    drawSuit(context: &context, size: size, time: t)
                }
            }
        } else {
            Canvas { context, size in
                drawSuit(context: &context, size: size, time: 0.4)
            }
        }
    }

    private func drawSuit(context: inout GraphicsContext, size: CGSize, time: Double) {
        let baseW: CGFloat = 180
        let baseH: CGFloat = 260
        let scale = min(size.width / baseW, size.height / baseH)
        let offsetX = (size.width - baseW * scale) / 2.0
        let offsetY = (size.height - baseH * scale) / 2.0

        let hoverY: CGFloat = animated ? CGFloat(sin(time * 2.1)) * 3.8 : 0
        let breath: CGFloat = animated ? CGFloat(sin(time * 2.8)) * 1.1 : 0
        let pulseBoost: Double = isSpeaking ? 1.0 : (isListening ? 0.85 : 0.55)
        let corePulse = CGFloat(0.72 + pulseBoost * 0.28 * (0.5 + 0.5 * sin(time * (isSpeaking ? 9.0 : 3.2))))
        let sway = animated ? CGFloat(sin(time * 1.8)) * 4.5 : 1.0

        var ctx = context
        ctx.translateBy(x: offsetX, y: offsetY)
        ctx.scaleBy(x: scale, y: scale)

        // Floor holographic shadow & reactor pool
        let floorRect = CGRect(x: 42, y: 238, width: 96, height: 14)
        ctx.fill(
            Path(ellipseIn: floorRect),
            with: .radialGradient(
                Gradient(colors: [
                    suit.coreGlow.opacity(0.32 * Double(corePulse)),
                    Color.black.opacity(0.45),
                    Color.clear
                ]),
                center: CGPoint(x: 90, y: 245),
                startRadius: 2,
                endRadius: 52
            )
        )

        ctx.translateBy(x: 0, y: hoverY)

        // Back layers
        if suit.hasHalo {
            drawCosmicHalo(context: &ctx, time: time, pulse: corePulse)
        }
        if suit.isSymbiote {
            drawSymbioteTendrils(context: &ctx, time: time)
        }
        if suit.hasWings {
            drawNanoWings(context: &ctx, time: time, sway: sway)
        }
        if let cloak = suit.cloakColor {
            drawCloak(context: &ctx, color: cloak, sway: sway)
        }
        if suit.hasCannon {
            drawShoulderCannon(context: &ctx)
        }

        // Animated boot thrusters
        drawThruster(context: &ctx, centerX: 72, topY: 229, time: time, phase: 0.0, corePulse: corePulse)
        drawThruster(context: &ctx, centerX: 108, topY: 229, time: time, phase: 1.4, corePulse: corePulse)

        // Legs & armored boots
        drawLeg(context: &ctx, side: -1)
        drawLeg(context: &ctx, side: 1)

        // Waist & hip armor
        drawPelvis(context: &ctx)

        // Arms & repulsor gauntlets
        drawArm(context: &ctx, side: -1, corePulse: corePulse, breath: breath)
        drawArm(context: &ctx, side: 1, corePulse: corePulse, breath: breath)

        // Torso & chest plate
        drawTorso(context: &ctx, corePulse: corePulse, breath: breath)

        // Helmet, faceplate, crown, or hood
        drawHead(context: &ctx, corePulse: corePulse, breath: breath)

        // Storm lightning overlay for Iron Thor
        if suit.hasLightning && animated {
            drawLightning(context: &ctx, time: time)
        }
    }

    private func metallicFill(from p1: CGPoint, to p2: CGPoint) -> GraphicsContext.Shading {
        .linearGradient(
            Gradient(stops: [
                .init(color: suit.primaryHi.opacity(0.98), location: 0.0),
                .init(color: suit.primaryHi, location: 0.24),
                .init(color: suit.primaryDark.opacity(0.92), location: 0.68),
                .init(color: suit.primaryDark, location: 1.0)
            ]),
            startPoint: p1,
            endPoint: p2
        )
    }

    private func trimFill(from p1: CGPoint, to p2: CGPoint) -> GraphicsContext.Shading {
        .linearGradient(
            Gradient(stops: [
                .init(color: Color.white.opacity(0.75), location: 0.0),
                .init(color: suit.trim, location: 0.35),
                .init(color: suit.trim.opacity(0.65), location: 1.0)
            ]),
            startPoint: p1,
            endPoint: p2
        )
    }

    private func drawCosmicHalo(context: inout GraphicsContext, time: Double, pulse: CGFloat) {
        let center = CGPoint(x: 90, y: 58)
        let aura = CGRect(x: center.x - 62, y: center.y - 62, width: 124, height: 124)
        context.fill(
            Path(ellipseIn: aura),
            with: .radialGradient(
                Gradient(colors: [
                    suit.trim.opacity(0.28 * Double(pulse)),
                    suit.primaryHi.opacity(0.18),
                    Color.clear
                ]),
                center: center,
                startRadius: 8,
                endRadius: 62
            )
        )

        var ring = Path()
        ring.addEllipse(in: CGRect(x: center.x - 48, y: center.y - 48, width: 96, height: 96))
        context.stroke(ring, with: .color(suit.trim.opacity(0.85)), lineWidth: 2.2)

        var innerRing = Path()
        innerRing.addEllipse(in: CGRect(x: center.x - 41, y: center.y - 41, width: 82, height: 82))
        context.stroke(innerRing, with: .color(suit.coreGlow.opacity(0.55)), lineWidth: 1.0)

        for i in 0..<8 {
            let angle = time * 0.65 + Double(i) * (.pi / 4.0)
            let sx = center.x + CGFloat(cos(angle)) * 48
            let sy = center.y + CGFloat(sin(angle)) * 48
            let dot = CGRect(x: sx - 2.2, y: sy - 2.2, width: 4.4, height: 4.4)
            context.fill(Path(ellipseIn: dot), with: .color(Color.white.opacity(0.92)))
        }
    }

    private func drawSymbioteTendrils(context: inout GraphicsContext, time: Double) {
        for i in 0..<6 {
            let side: CGFloat = i % 2 == 0 ? -1 : 1
            let idx = CGFloat(i / 2)
            let wave = CGFloat(sin(time * 3.1 + Double(i) * 1.1)) * 6.0
            let startX = 90 + side * (22 + idx * 9)
            let startY = 82 + idx * 24

            var path = Path()
            path.move(to: CGPoint(x: startX, y: startY))
            path.addCurve(
                to: CGPoint(x: startX + side * (26 + idx * 6) + wave, y: startY + 26 - idx * 8),
                control1: CGPoint(x: startX + side * 18, y: startY - 12 + wave * 0.6),
                control2: CGPoint(x: startX + side * 28, y: startY + 18 - wave * 0.5)
            )
            context.stroke(path, with: .color(Color(red: 0.05, green: 0.05, blue: 0.08)), style: StrokeStyle(lineWidth: 4.8 - idx * 0.9, lineCap: .round))
            context.stroke(path, with: .color(suit.coreGlow.opacity(0.35)), style: StrokeStyle(lineWidth: 1.0, lineCap: .round))
        }
    }

    private func drawNanoWings(context: inout GraphicsContext, time: Double, sway: CGFloat) {
        let flutter = CGFloat(sin(time * 2.4)) * 2.5
        for side: CGFloat in [-1, 1] {
            var wing = Path()
            wing.move(to: CGPoint(x: 90 + side * 22, y: 78))
            wing.addLine(to: CGPoint(x: 90 + side * 70, y: 54 + flutter))
            wing.addLine(to: CGPoint(x: 90 + side * 62, y: 86 + sway * 0.25))
            wing.addLine(to: CGPoint(x: 90 + side * 46, y: 98 + flutter * 0.6))
            wing.addLine(to: CGPoint(x: 90 + side * 22, y: 112))
            wing.closeSubpath()

            context.fill(wing, with: metallicFill(from: CGPoint(x: 90 + side * 22, y: 76), to: CGPoint(x: 90 + side * 70, y: 96)))
            context.stroke(wing, with: .color(suit.trim.opacity(0.75)), lineWidth: 1.1)

            var vein = Path()
            vein.move(to: CGPoint(x: 90 + side * 28, y: 84))
            vein.addLine(to: CGPoint(x: 90 + side * 61, y: 66 + flutter * 0.8))
            context.stroke(vein, with: .color(suit.coreGlow.opacity(0.9)), lineWidth: 1.6)

            var vein2 = Path()
            vein2.move(to: CGPoint(x: 90 + side * 30, y: 92))
            vein2.addLine(to: CGPoint(x: 90 + side * 52, y: 86 + flutter * 0.5))
            context.stroke(vein2, with: .color(suit.coreGlow.opacity(0.65)), lineWidth: 1.2)
        }
    }

    private func drawCloak(context: inout GraphicsContext, color: Color, sway: CGFloat) {
        var cloak = Path()
        cloak.move(to: CGPoint(x: 52, y: 68))
        cloak.addLine(to: CGPoint(x: 128, y: 68))
        cloak.addCurve(
            to: CGPoint(x: 148 + sway, y: 218),
            control1: CGPoint(x: 140, y: 118),
            control2: CGPoint(x: 142 + sway * 0.6, y: 174)
        )
        cloak.addQuadCurve(to: CGPoint(x: 90 + sway * 0.5, y: 224), control: CGPoint(x: 122 + sway, y: 230))
        cloak.addQuadCurve(to: CGPoint(x: 32 + sway, y: 216), control: CGPoint(x: 58 + sway * 0.4, y: 228))
        cloak.addCurve(
            to: CGPoint(x: 52, y: 68),
            control1: CGPoint(x: 38 + sway * 0.5, y: 172),
            control2: CGPoint(x: 40, y: 116)
        )
        cloak.closeSubpath()

        context.fill(
            cloak,
            with: .linearGradient(
                Gradient(stops: [
                    .init(color: color.opacity(0.95), location: 0.0),
                    .init(color: color.opacity(0.75), location: 0.55),
                    .init(color: Color.black.opacity(0.75), location: 1.0)
                ]),
                startPoint: CGPoint(x: 90, y: 68),
                endPoint: CGPoint(x: 90, y: 226)
            )
        )
        context.stroke(cloak, with: .color(suit.trim.opacity(0.5)), lineWidth: 1.1)

        // Subtle inner drapery folds
        for foldX in [66.0, 90.0, 114.0] {
            var fold = Path()
            fold.move(to: CGPoint(x: foldX, y: 78))
            fold.addQuadCurve(to: CGPoint(x: foldX + sway * 0.7, y: 218), control: CGPoint(x: foldX + sway * 0.25, y: 148))
            context.stroke(fold, with: .color(Color.black.opacity(0.28)), lineWidth: 2.2)
        }
    }

    private func drawShoulderCannon(context: inout GraphicsContext) {
        var arm = Path()
        arm.move(to: CGPoint(x: 118, y: 78))
        arm.addLine(to: CGPoint(x: 132, y: 54))
        arm.addLine(to: CGPoint(x: 139, y: 56))
        arm.addLine(to: CGPoint(x: 126, y: 80))
        arm.closeSubpath()
        context.fill(arm, with: .color(Color(red: 0.20, green: 0.22, blue: 0.26)))

        let body = CGRect(x: 128, y: 40, width: 22, height: 18)
        context.fill(Path(roundedRect: body, cornerRadius: 3), with: metallicFill(from: CGPoint(x: 128, y: 40), to: CGPoint(x: 150, y: 58)))
        context.stroke(Path(roundedRect: body, cornerRadius: 3), with: .color(Color.white.opacity(0.25)), lineWidth: 0.9)

        // Rotary barrel face
        for barY in [43.0, 48.0, 53.0] {
            let barrel = CGRect(x: 148, y: barY, width: 12, height: 3.2)
            context.fill(Path(roundedRect: barrel, cornerRadius: 1.4), with: .color(Color(red: 0.14, green: 0.15, blue: 0.18)))
            context.fill(Path(ellipseIn: CGRect(x: 158, y: barY + 0.4, width: 2.4, height: 2.4)), with: .color(suit.coreGlow.opacity(0.8)))
        }
    }

    private func drawThruster(context: inout GraphicsContext, centerX: CGFloat, topY: CGFloat, time: Double, phase: Double, corePulse: CGFloat) {
        let flare: CGFloat = animated ? CGFloat(sin(time * 22.0 + phase)) * 4.0 : 0.0
        let flameH: CGFloat = 17.0 + flare + corePulse * 5.0

        var outer = Path()
        outer.move(to: CGPoint(x: centerX - 8, y: topY))
        outer.addQuadCurve(to: CGPoint(x: centerX, y: topY + flameH), control: CGPoint(x: centerX - 6, y: topY + flameH * 0.65))
        outer.addQuadCurve(to: CGPoint(x: centerX + 8, y: topY), control: CGPoint(x: centerX + 6, y: topY + flameH * 0.65))
        outer.closeSubpath()

        context.fill(
            outer,
            with: .linearGradient(
                Gradient(colors: [
                    Color.white,
                    suit.coreGlow,
                    suit.coreGlow.opacity(0.0)
                ]),
                startPoint: CGPoint(x: centerX, y: topY),
                endPoint: CGPoint(x: centerX, y: topY + flameH)
            )
        )
    }

    private func drawLeg(context: inout GraphicsContext, side: CGFloat) {
        let cx = 90 + side * 18

        // Thigh plate
        var thigh = Path()
        thigh.move(to: CGPoint(x: cx - 12, y: 146))
        thigh.addLine(to: CGPoint(x: cx + 12, y: 146))
        thigh.addLine(to: CGPoint(x: cx + 10.5, y: 184))
        thigh.addLine(to: CGPoint(x: cx - 10.5, y: 184))
        thigh.closeSubpath()
        context.fill(thigh, with: metallicFill(from: CGPoint(x: cx - 12, y: 146), to: CGPoint(x: cx + 12, y: 184)))
        context.stroke(thigh, with: .color(Color.black.opacity(0.45)), lineWidth: 0.9)

        // Inner trim strip on thigh
        let thighStrip = CGRect(x: cx + side * 2 - 2.5, y: 152, width: 5, height: 24)
        context.fill(Path(roundedRect: thighStrip, cornerRadius: 2), with: trimFill(from: CGPoint(x: cx - 3, y: 152), to: CGPoint(x: cx + 3, y: 176)))

        // Hydraulic knee joint
        let knee = CGRect(x: cx - 10.5, y: 181, width: 21, height: 11)
        context.fill(Path(roundedRect: knee, cornerRadius: 4), with: .color(Color(red: 0.14, green: 0.16, blue: 0.21)))
        let kneeCap = CGRect(x: cx - 8, y: 182.5, width: 16, height: 8)
        context.fill(Path(roundedRect: kneeCap, cornerRadius: 3), with: metallicFill(from: CGPoint(x: cx - 8, y: 182), to: CGPoint(x: cx + 8, y: 191)))

        // Shin greave
        var shin = Path()
        shin.move(to: CGPoint(x: cx - 10.5, y: 191))
        shin.addLine(to: CGPoint(x: cx + 10.5, y: 191))
        shin.addLine(to: CGPoint(x: cx + 12, y: 222))
        shin.addLine(to: CGPoint(x: cx - 12, y: 222))
        shin.closeSubpath()
        context.fill(shin, with: metallicFill(from: CGPoint(x: cx - 12, y: 191), to: CGPoint(x: cx + 12, y: 222)))
        context.stroke(shin, with: .color(Color.white.opacity(0.18)), lineWidth: 0.8)

        // Vertical specular ridge
        var ridge = Path()
        ridge.move(to: CGPoint(x: cx - side * 2, y: 194))
        ridge.addLine(to: CGPoint(x: cx - side * 2, y: 219))
        context.stroke(ridge, with: .color(Color.white.opacity(0.32)), lineWidth: 1.5)

        // Boot
        context.fill(
            Path(roundedRect: CGRect(x: cx - 13.5, y: 220, width: 27, height: 11), cornerRadius: 4),
            with: trimFill(from: CGPoint(x: cx - 13, y: 220), to: CGPoint(x: cx + 13, y: 231))
        )
        context.fill(
            Path(roundedRect: CGRect(x: cx - 11.5, y: 227, width: 23, height: 4), cornerRadius: 2),
            with: .color(suit.primaryDark)
        )
    }

    private func drawPelvis(context: inout GraphicsContext) {
        var waist = Path()
        waist.move(to: CGPoint(x: 68, y: 126))
        waist.addLine(to: CGPoint(x: 112, y: 126))
        waist.addLine(to: CGPoint(x: 108, y: 146))
        waist.addLine(to: CGPoint(x: 72, y: 146))
        waist.closeSubpath()
        context.fill(waist, with: .color(Color(red: 0.12, green: 0.13, blue: 0.17)))

        // Segmented ab plates
        for row in 0..<3 {
            let y = 128.0 + Double(row) * 5.8
            let w = 32.0 - Double(row) * 2.0
            let plate = CGRect(x: 90 - w / 2, y: y, width: w, height: 4.5)
            context.fill(Path(roundedRect: plate, cornerRadius: 1.5), with: metallicFill(from: CGPoint(x: 74, y: y), to: CGPoint(x: 106, y: y + 4)))
        }

        // Armored belt / hip block
        var belt = Path()
        belt.move(to: CGPoint(x: 62, y: 140))
        belt.addLine(to: CGPoint(x: 118, y: 140))
        belt.addLine(to: CGPoint(x: 112, y: 154))
        belt.addLine(to: CGPoint(x: 90, y: 162))
        belt.addLine(to: CGPoint(x: 68, y: 154))
        belt.closeSubpath()
        context.fill(belt, with: trimFill(from: CGPoint(x: 62, y: 140), to: CGPoint(x: 118, y: 162)))
        context.stroke(belt, with: .color(Color.black.opacity(0.4)), lineWidth: 0.9)

        let centerBuckle = CGRect(x: 82, y: 142, width: 16, height: 11)
        context.fill(Path(roundedRect: centerBuckle, cornerRadius: 3), with: metallicFill(from: CGPoint(x: 82, y: 142), to: CGPoint(x: 98, y: 153)))
    }

    private func drawArm(context: inout GraphicsContext, side: CGFloat, corePulse: CGFloat, breath: CGFloat) {
        let shoulderX = 90 + side * 38
        let shoulderY = 82 - breath * 0.6

        // Sculpted Pauldron
        var pauldron = Path()
        pauldron.addEllipse(in: CGRect(x: shoulderX - 16, y: shoulderY - 12, width: 32, height: 24))
        context.fill(pauldron, with: metallicFill(from: CGPoint(x: shoulderX - 16, y: shoulderY - 12), to: CGPoint(x: shoulderX + 16, y: shoulderY + 12)))
        context.stroke(pauldron, with: .color(suit.trim.opacity(0.7)), lineWidth: 1.2)

        // Pauldron specular arc
        var sheen = Path()
        sheen.addArc(center: CGPoint(x: shoulderX, y: shoulderY - 2), radius: 11, startAngle: .degrees(200), endAngle: .degrees(330), clockwise: false)
        context.stroke(sheen, with: .color(Color.white.opacity(0.48)), lineWidth: 1.6)

        // Bicep
        let bicepX = 90 + side * 45
        let bicep = CGRect(x: bicepX - 9, y: shoulderY + 8, width: 18, height: 34)
        context.fill(Path(roundedRect: bicep, cornerRadius: 7), with: trimFill(from: CGPoint(x: bicepX - 9, y: shoulderY + 8), to: CGPoint(x: bicepX + 9, y: shoulderY + 42)))

        // Hydraulic elbow joint
        let elbow = CGRect(x: bicepX - 7.5, y: shoulderY + 38, width: 15, height: 10)
        context.fill(Path(roundedRect: elbow, cornerRadius: 4), with: .color(Color(red: 0.14, green: 0.15, blue: 0.20)))

        // Forearm gauntlet
        var forearm = Path()
        let wristX = 90 + side * 50
        let forearmTopY = shoulderY + 45
        forearm.move(to: CGPoint(x: bicepX - 10, y: forearmTopY))
        forearm.addLine(to: CGPoint(x: bicepX + 10, y: forearmTopY))
        forearm.addLine(to: CGPoint(x: wristX + 8.5, y: forearmTopY + 34))
        forearm.addLine(to: CGPoint(x: wristX - 8.5, y: forearmTopY + 34))
        forearm.closeSubpath()
        context.fill(forearm, with: metallicFill(from: CGPoint(x: wristX - 11, y: forearmTopY), to: CGPoint(x: wristX + 11, y: forearmTopY + 34)))
        context.stroke(forearm, with: .color(Color.white.opacity(0.2)), lineWidth: 0.9)

        // Repulsor palm glow
        let handCenter = CGPoint(x: wristX, y: forearmTopY + 41)
        context.fill(
            Path(ellipseIn: CGRect(x: handCenter.x - 10, y: handCenter.y - 10, width: 20, height: 20)),
            with: .radialGradient(
                Gradient(colors: [
                    suit.coreGlow.opacity(0.75 * Double(corePulse)),
                    suit.coreGlow.opacity(0.0)
                ]),
                center: handCenter,
                startRadius: 1,
                endRadius: 10
            )
        )
        context.fill(
            Path(ellipseIn: CGRect(x: handCenter.x - 7, y: handCenter.y - 6.5, width: 14, height: 13)),
            with: .color(suit.primaryDark)
        )
        context.fill(
            Path(ellipseIn: CGRect(x: handCenter.x - 3.5, y: handCenter.y - 3.5, width: 7, height: 7)),
            with: .color(Color.white.opacity(0.95))
        )
    }

    private func drawTorso(context: inout GraphicsContext, corePulse: CGFloat, breath: CGFloat) {
        let topY = 72 - breath * 0.6

        // Trapezoid metallic chest shell
        var chest = Path()
        chest.move(to: CGPoint(x: 56, y: topY))
        chest.addLine(to: CGPoint(x: 124, y: topY))
        chest.addLine(to: CGPoint(x: 118, y: topY + 56))
        chest.addLine(to: CGPoint(x: 90, y: topY + 62))
        chest.addLine(to: CGPoint(x: 62, y: topY + 56))
        chest.closeSubpath()
        context.fill(chest, with: metallicFill(from: CGPoint(x: 56, y: topY), to: CGPoint(x: 124, y: topY + 62)))
        context.stroke(chest, with: .color(Color.white.opacity(0.24)), lineWidth: 1.0)

        // Sculpted clavicle / pectoral panels
        for side: CGFloat in [-1, 1] {
            var pec = Path()
            pec.move(to: CGPoint(x: 90 + side * 4, y: topY + 12))
            pec.addLine(to: CGPoint(x: 90 + side * 30, y: topY + 6))
            pec.addLine(to: CGPoint(x: 90 + side * 26, y: topY + 36))
            pec.addLine(to: CGPoint(x: 90 + side * 6, y: topY + 42))
            pec.closeSubpath()
            context.stroke(pec, with: .color(suit.trim.opacity(0.45)), lineWidth: 1.1)

            // Specular highlight bar
            var spec = Path()
            spec.move(to: CGPoint(x: 90 + side * 9, y: topY + 13))
            spec.addLine(to: CGPoint(x: 90 + side * 26, y: topY + 9))
            context.stroke(spec, with: .color(Color.white.opacity(0.38)), lineWidth: 2.0)
        }

        // Punisher Skull emblem override
        if suit.hasSkull {
            drawSkullCrest(context: &context, centerY: topY + 28)
        } else {
            // Collar trim
            var collar = Path()
            collar.move(to: CGPoint(x: 72, y: topY))
            collar.addLine(to: CGPoint(x: 90, y: topY + 10))
            collar.addLine(to: CGPoint(x: 108, y: topY))
            context.stroke(collar, with: trimFill(from: CGPoint(x: 72, y: topY), to: CGPoint(x: 108, y: topY + 10)), lineWidth: 3.0)

            // Arc Reactor bloom & housing
            let center = CGPoint(x: 90, y: topY + 26)
            context.fill(
                Path(ellipseIn: CGRect(x: center.x - 24, y: center.y - 24, width: 48, height: 48)),
                with: .radialGradient(
                    Gradient(colors: [
                        suit.coreGlow.opacity(0.62 * Double(corePulse)),
                        suit.coreGlow.opacity(0.18 * Double(corePulse)),
                        Color.clear
                    ]),
                    center: center,
                    startRadius: 2,
                    endRadius: 24
                )
            )

            // Reactor bezel
            context.fill(
                Path(ellipseIn: CGRect(x: center.x - 11.5, y: center.y - 11.5, width: 23, height: 23)),
                with: .color(Color(red: 0.14, green: 0.16, blue: 0.21))
            )
            context.stroke(
                Path(ellipseIn: CGRect(x: center.x - 11.5, y: center.y - 11.5, width: 23, height: 23)),
                with: .color(suit.trim.opacity(0.85)),
                lineWidth: 1.4
            )
            context.fill(
                Path(ellipseIn: CGRect(x: center.x - 8, y: center.y - 8, width: 16, height: 16)),
                with: .color(suit.coreGlow.opacity(0.95))
            )
            context.fill(
                Path(ellipseIn: CGRect(x: center.x - 4.8, y: center.y - 4.8, width: 9.6, height: 9.6)),
                with: .color(Color.white.opacity(0.96))
            )
        }
    }

    private func drawSkullCrest(context: inout GraphicsContext, centerY: CGFloat) {
        var skull = Path()
        skull.addEllipse(in: CGRect(x: 78, y: centerY - 14, width: 24, height: 22))
        context.fill(skull, with: .color(Color.white.opacity(0.92)))

        // Cheek/jaw fangs
        for x in [82.0, 86.5, 91.0, 95.5] {
            let tooth = CGRect(x: x - 1.4, y: centerY + 5, width: 2.8, height: 11)
            context.fill(Path(roundedRect: tooth, cornerRadius: 1), with: .color(Color.white.opacity(0.9)))
        }
        // Eye sockets
        context.fill(Path(ellipseIn: CGRect(x: 82, y: centerY - 5, width: 6, height: 5)), with: .color(Color.black))
        context.fill(Path(ellipseIn: CGRect(x: 92, y: centerY - 5, width: 6, height: 5)), with: .color(Color.black))
        // Nose triangle
        var nose = Path()
        nose.move(to: CGPoint(x: 90, y: centerY + 0.5))
        nose.addLine(to: CGPoint(x: 87.5, y: centerY + 4.5))
        nose.addLine(to: CGPoint(x: 92.5, y: centerY + 4.5))
        nose.closeSubpath()
        context.fill(nose, with: .color(Color.black))
    }

    private func drawHead(context: inout GraphicsContext, corePulse: CGFloat, breath: CGFloat) {
        let headY = 26 - breath * 0.8

        // Armored neck
        context.fill(
            Path(roundedRect: CGRect(x: 81, y: headY + 38, width: 18, height: 11), cornerRadius: 2),
            with: .color(Color(red: 0.14, green: 0.15, blue: 0.20))
        )

        // Hood back layer (Doom / Infamous)
        if suit.hasHood, let cloak = suit.cloakColor {
            var hood = Path()
            hood.move(to: CGPoint(x: 63, y: headY + 44))
            hood.addCurve(to: CGPoint(x: 90, y: headY - 8), control1: CGPoint(x: 59, y: headY + 8), control2: CGPoint(x: 72, y: headY - 9))
            hood.addCurve(to: CGPoint(x: 117, y: headY + 44), control1: CGPoint(x: 108, y: headY - 9), control2: CGPoint(x: 121, y: headY + 8))
            hood.closeSubpath()
            context.fill(hood, with: .color(cloak.opacity(0.96)))
            context.stroke(hood, with: .color(suit.trim.opacity(0.55)), lineWidth: 1.2)
        }

        // Helmet dome
        let helmetRect = CGRect(x: 70, y: headY, width: 40, height: 44)
        context.fill(
            Path(roundedRect: helmetRect, cornerRadius: 16),
            with: metallicFill(from: CGPoint(x: 70, y: headY), to: CGPoint(x: 110, y: headY + 44))
        )
        context.stroke(
            Path(roundedRect: helmetRect, cornerRadius: 16),
            with: .color(Color.white.opacity(0.26)),
            lineWidth: 1.0
        )

        // Sculpted faceplate
        var mask = Path()
        mask.move(to: CGPoint(x: 75, y: headY + 12))
        mask.addLine(to: CGPoint(x: 84, y: headY + 9))
        mask.addLine(to: CGPoint(x: 90, y: headY + 13))
        mask.addLine(to: CGPoint(x: 96, y: headY + 9))
        mask.addLine(to: CGPoint(x: 105, y: headY + 12))
        mask.addLine(to: CGPoint(x: 103, y: headY + 34))
        mask.addLine(to: CGPoint(x: 97, y: headY + 42))
        mask.addLine(to: CGPoint(x: 83, y: headY + 42))
        mask.addLine(to: CGPoint(x: 77, y: headY + 34))
        mask.closeSubpath()

        let maskShading: GraphicsContext.Shading = suit.hasHood
            ? metallicFill(from: CGPoint(x: 75, y: headY + 9), to: CGPoint(x: 105, y: headY + 42))
            : trimFill(from: CGPoint(x: 75, y: headY + 9), to: CGPoint(x: 105, y: headY + 42))
        context.fill(mask, with: maskShading)
        context.stroke(mask, with: .color(Color.black.opacity(0.45)), lineWidth: 0.9)

        // Glowing eye slits
        for side: CGFloat in [-1, 1] {
            var eye = Path()
            eye.move(to: CGPoint(x: 90 + side * 4, y: headY + 23))
            eye.addLine(to: CGPoint(x: 90 + side * 12.5, y: headY + 20.5))
            eye.addLine(to: CGPoint(x: 90 + side * 11.5, y: headY + 24.5))
            eye.addLine(to: CGPoint(x: 90 + side * 4.5, y: headY + 25.5))
            eye.closeSubpath()

            // Glow halo
            context.fill(
                Path(ellipseIn: CGRect(x: 90 + side * 8.5 - 8, y: headY + 23 - 6, width: 16, height: 12)),
                with: .radialGradient(
                    Gradient(colors: [suit.coreGlow.opacity(0.55 * Double(corePulse)), Color.clear]),
                    center: CGPoint(x: 90 + side * 8.5, y: headY + 23),
                    startRadius: 1,
                    endRadius: 8
                )
            )
            context.fill(eye, with: .color(Color.white.opacity(0.95)))
        }

        // Jaw seam line
        var jaw = Path()
        jaw.move(to: CGPoint(x: 83, y: headY + 35))
        jaw.addLine(to: CGPoint(x: 97, y: headY + 35))
        context.stroke(jaw, with: .color(Color.black.opacity(0.55)), lineWidth: 1.5)

        // Crown (Emperor Stark)
        if suit.hasCrown {
            var crown = Path()
            crown.move(to: CGPoint(x: 72, y: headY + 7))
            crown.addLine(to: CGPoint(x: 74, y: headY - 10))
            crown.addLine(to: CGPoint(x: 82, y: headY - 2))
            crown.addLine(to: CGPoint(x: 90, y: headY - 15))
            crown.addLine(to: CGPoint(x: 98, y: headY - 2))
            crown.addLine(to: CGPoint(x: 106, y: headY - 10))
            crown.addLine(to: CGPoint(x: 108, y: headY + 7))
            crown.closeSubpath()
            context.fill(crown, with: trimFill(from: CGPoint(x: 72, y: headY - 15), to: CGPoint(x: 108, y: headY + 7)))
            context.stroke(crown, with: .color(Color.white.opacity(0.6)), lineWidth: 0.9)
            context.fill(Path(ellipseIn: CGRect(x: 87.5, y: headY - 3, width: 5, height: 5)), with: .color(suit.coreGlow))
        }

        // Helmet specular gleam
        var domeSheen = Path()
        domeSheen.addArc(center: CGPoint(x: 90, y: headY + 14), radius: 14, startAngle: .degrees(205), endAngle: .degrees(305), clockwise: false)
        context.stroke(domeSheen, with: .color(Color.white.opacity(0.45)), lineWidth: 1.8)
    }

    private func drawLightning(context: inout GraphicsContext, time: Double) {
        let flicker = sin(time * 19.0)
        guard flicker > -0.2 else { return }
        let jitter = CGFloat(sin(time * 31.0)) * 5.0

        for side: CGFloat in [-1, 1] {
            var bolt = Path()
            bolt.move(to: CGPoint(x: 90 + side * 34, y: 40))
            bolt.addLine(to: CGPoint(x: 90 + side * 52 + jitter, y: 68))
            bolt.addLine(to: CGPoint(x: 90 + side * 40 - jitter * 0.5, y: 84))
            bolt.addLine(to: CGPoint(x: 90 + side * 62 + jitter, y: 120))
            context.stroke(bolt, with: .color(suit.coreGlow.opacity(0.75)), style: StrokeStyle(lineWidth: 3.0, lineJoin: .round))
            context.stroke(bolt, with: .color(Color.white.opacity(0.95)), style: StrokeStyle(lineWidth: 1.2, lineJoin: .round))
        }
    }
}

private extension CGFloat {
    var signValue: CGFloat { self < 0 ? -1 : 1 }
}
