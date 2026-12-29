import React from 'react';
import { Image, StyleSheet, View } from 'react-native';
import Svg, { Circle, Path, Rect } from 'react-native-svg';
import { useTheme } from '../../context/ThemeContext';

const DEVSAM_LOGO = require('../../../../public/assets/aistudio/devsamp-symbol-color-app-icon-512_02ceb396.png');

interface ScallopedHeroBadgeProps {
  variant: 'login' | 'otp';
  size?: number;
}

function buildScallopPath(size: number, lobes = 12): string {
  const c = size / 2;
  const outerR = size * 0.45;
  const innerR = size * 0.385;
  const steps = 120;
  let d = '';
  for (let i = 0; i <= steps; i++) {
    const theta = (2 * Math.PI * i) / steps;
    const wave = 0.5 + 0.5 * Math.cos(lobes * theta);
    const r = innerR + (outerR - innerR) * wave;
    const x = c + r * Math.cos(theta);
    const y = c + r * Math.sin(theta);
    d += `${i === 0 ? 'M' : 'L'}${x.toFixed(2)},${y.toFixed(2)} `;
  }
  return `${d}Z`;
}

export function ScallopedHeroBadge({
  variant,
  size = 152,
}: ScallopedHeroBadgeProps) {
  const { colors } = useTheme();
  const fill = variant === 'login' ? colors.pastel.lemon.bg : colors.pastel.mint.bg;
  const barColor = colors.pastel.amber.fg;
  const bubbleColor = colors.otpOrange;
  const phoneW = size * 0.38;
  const phoneH = size * 0.62;
  const phoneX = (size - phoneW) / 2;
  const phoneY = size * 0.5 - phoneH * 0.44;
  const cx = size / 2;
  const logoSize = phoneW * 0.68;
  const logoCenterY = variant === 'login' ? phoneY + phoneH * 0.44 : phoneY + phoneH * 0.55;

  return (
    <View style={[styles.wrap, { width: size, height: size }]} accessibilityLabel={`${variant} illustration badge`}>
      <Svg width={size} height={size} viewBox={`0 0 ${size} ${size}`}>
        <Path
          d={buildScallopPath(size)}
          fill={fill}
          stroke={colors.textPrimary}
          strokeWidth={2}
        />
        <Rect
          x={phoneX}
          y={phoneY}
          width={phoneW}
          height={phoneH}
          rx={10}
          fill={colors.background}
          stroke={colors.textPrimary}
          strokeWidth={2.2}
        />
        <Rect
          x={cx - phoneW * 0.14}
          y={phoneY + phoneH * 0.08}
          width={phoneW * 0.28}
          height={phoneH * 0.04}
          rx={3}
          fill={colors.textPrimary}
        />

        {variant === 'login' ? (
          <>
            <Rect
              x={cx - phoneW * 0.32}
              y={phoneY + phoneH * 0.7}
              width={phoneW * 0.64}
              height={phoneH * 0.08}
              rx={4}
              fill={barColor}
            />
            <Rect
              x={cx - phoneW * 0.32}
              y={phoneY + phoneH * 0.82}
              width={phoneW * 0.64}
              height={phoneH * 0.08}
              rx={4}
              fill={barColor}
            />
          </>
        ) : (
          <>
            <Rect
              x={cx - phoneW * 0.14}
              y={phoneY - phoneH * 0.08}
              width={phoneW * 0.92}
              height={phoneH * 0.24}
              rx={7}
              fill={bubbleColor}
              stroke={colors.textPrimary}
              strokeWidth={1.8}
            />
            <Circle cx={cx + phoneW * 0.12} cy={phoneY + phoneH * 0.04} r={3} fill={colors.background} />
            <Circle cx={cx + phoneW * 0.32} cy={phoneY + phoneH * 0.04} r={3} fill={colors.background} />
            <Circle cx={cx + phoneW * 0.52} cy={phoneY + phoneH * 0.04} r={3} fill={colors.background} />
          </>
        )}
      </Svg>
      <Image
        source={DEVSAM_LOGO}
        style={{
          position: 'absolute',
          width: logoSize,
          height: logoSize,
          left: cx - logoSize / 2,
          top: logoCenterY - logoSize / 2,
          borderRadius: logoSize * 0.24,
        }}
        resizeMode="contain"
        accessibilityLabel="DevSam Academy Logo"
      />
    </View>
  );
}

const styles = StyleSheet.create({
  wrap: {
    alignItems: 'center',
    justifyContent: 'center',
  },
});
