#!/usr/bin/env python3

import pandas as pd
import numpy as np
from tqdm import tqdm
import sys

def calculate_user_statistics(user_data):
    """Calculate statistics for a single user's betting data."""
    
    # Calculate daily aggregates first
    daily_stats = user_data.groupby('Date').agg({
        'NumberofBets': 'sum',
        'Turnover': 'sum',  # total amount staked per day
        'Hold': 'sum'       # total amount lost per day
    }).reset_index()
    
    # Calculate payouts (Turnover - Hold = Payout)
    daily_stats['Payout'] = daily_stats['Turnover'] - daily_stats['Hold']
    
    # Calculate net position (Payout - Turnover = Net Position)
    daily_stats['NetPosition'] = daily_stats['Payout'] - daily_stats['Turnover']
    
    stats = {
        'NUM_BETTING_DAYS': len(daily_stats),
        'AVG_BETS_PER_DAY': round(daily_stats['NumberofBets'].mean(), 2),
        'AVG_TOTAL_STAKE_PER_DAY': round(daily_stats['Turnover'].mean(), 2),
        'AVG_TOTAL_PAYOUT_PER_DAY': round(daily_stats['Payout'].mean(), 2),
        'AVG_TOTAL_NET_POSITION_PER_DAY': round(daily_stats['NetPosition'].mean(), 2),
        'AVG_STAKE_PER_BET': round(user_data['Turnover'].sum() / user_data['NumberofBets'].sum(), 2),
        'NET_ROI': round((user_data['Turnover'].sum() - user_data['Hold'].sum() - user_data['Turnover'].sum()) / user_data['Turnover'].sum(), 2),
        'MAX_STAKE_PER_DAY': round(daily_stats['Turnover'].max(), 2),
        'MIN_STAKE_PER_DAY': round(daily_stats['Turnover'].min(), 2),
        'STDDEV_STAKE_PER_DAY': daily_stats['Turnover'].std(),  # keeping full precision
        'MAX_PAYOUT_PER_DAY': round(daily_stats['Payout'].max(), 2),
        'MIN_PAYOUT_PER_DAY': round(daily_stats['Payout'].min(), 2),
        'STDDEV_PAYOUT_PER_DAY': daily_stats['Payout'].std(),  # keeping full precision
        'MAX_NET_POSITION_PER_DAY': round(daily_stats['NetPosition'].max(), 2),
        'MIN_NET_POSITION_PER_DAY': round(daily_stats['NetPosition'].min(), 2),
        'STDDEV_NET_POSITION_PER_DAY': daily_stats['NetPosition'].std()  # keeping full precision
    }
    
    return stats

def process_betting_data(input_file, output_file):
    try:
        print("Reading input file...")
        # First read everything as string
        df = pd.read_csv(input_file, dtype=str)
        
        print("Converting data types...")
        # Convert columns one by one with error handling
        df['UserID'] = pd.to_numeric(df['UserID'], errors='coerce')
        df['ProductType'] = pd.to_numeric(df['ProductType'], errors='coerce')
        df['Turnover'] = pd.to_numeric(df['Turnover'], errors='coerce')
        df['Hold'] = pd.to_numeric(df['Hold'], errors='coerce')
        df['NumberofBets'] = pd.to_numeric(df['NumberofBets'], errors='coerce')
        df['Date'] = pd.to_datetime(df['Date'], errors='coerce')
        
        # Data validation
        print("Validating data...")
        if df.isnull().any().any():
            print("Warning: Input file contains missing values. These will be excluded from analysis.")
            df = df.dropna()
            
        # Ensure all numeric columns are positive
        numeric_cols = ['Turnover', 'Hold', 'NumberofBets']
        for col in numeric_cols:
            invalid_rows = df[df[col] < 0]
            if len(invalid_rows) > 0:
                print(f"Warning: Found {len(invalid_rows)} rows with negative {col}. These will be excluded.")
                df = df[df[col] >= 0]

        # Get unique users
        unique_users = df['UserID'].unique()
        num_users = len(unique_users)
        print(f"Number of unique UserIDs: {num_users:,}")
        
        # Process each user
        print("Calculating statistics for each user...")
        all_stats = []
        
        for user_id in tqdm(unique_users, desc="Processing users"):
            user_data = df[df['UserID'] == user_id].copy()
            try:
                stats = calculate_user_statistics(user_data)
                stats['UserID'] = user_id
                all_stats.append(stats)
            except Exception as e:
                print(f"Warning: Error processing UserID {user_id}: {str(e)}")
                continue
        
        # Create output DataFrame
        print("Creating output DataFrame...")
        output_df = pd.DataFrame(all_stats)
        
        # Reorder columns to put UserID first
        columns = ['UserID'] + [col for col in output_df.columns if col != 'UserID']
        output_df = output_df[columns]
        
        # Sort by UserID
        print("Sorting data...")
        output_df = output_df.sort_values('UserID')
        
        # Write to file
        print("Writing to file...")
        output_df.to_csv(output_file, index=False, float_format='%.2f')  # format all floats to 2 decimal places
        
        # Overwrite the standard deviation columns with full precision
        output_df_full = pd.DataFrame(all_stats)
        std_columns = ['STDDEV_STAKE_PER_DAY', 'STDDEV_PAYOUT_PER_DAY', 'STDDEV_NET_POSITION_PER_DAY']
        
        # Read back the file and update standard deviation columns
        final_df = pd.read_csv(output_file)
        for col in std_columns:
            final_df[col] = output_df_full[col]
        
        # Write the final version with mixed precision
        final_df.to_csv(output_file, index=False)
        
        print(f"Processing complete. Generated statistics for {len(output_df):,} users in {output_file}")
        
        # Print some basic statistics about the output
        print("\nSummary statistics:")
        print(f"Average number of betting days per user: {output_df['NUM_BETTING_DAYS'].mean():.2f}")
        print(f"Average ROI across all users: {output_df['NET_ROI'].mean():.2f}")
        
    except FileNotFoundError:
        print("Error: Input file not found")
    except Exception as e:
        print(f"An error occurred: {str(e)}")
        import traceback
        print(traceback.format_exc())

if __name__ == "__main__":
    if len(sys.argv) != 3:
        print("Usage: python analyze_betting_stats.py input_file output_file")
        print("Example: python analyze_betting_stats.py raw_dataset_II betting_statistics")
        sys.exit(1)
    
    input_file = sys.argv[1]
    output_file = sys.argv[2]
    process_betting_data(input_file, output_file)